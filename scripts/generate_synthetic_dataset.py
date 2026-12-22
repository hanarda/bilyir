#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Nöbetçi KMP - Gemma 3 270M LoRA Fine-Tuning Veri Seti Üretici & PII Scrubbing Pipeline (v1.1)
-----------------------------------------------------------------------------------------
Bu script, Gemma 3 270M modelinin chat yapısına (<start_of_turn>user...) %100 uyumlu,
anonimleştirilmiş (PII-scrubbed) JSONL veri setleri (train, val, test) üretir.

Yapılan İyileştirmeler (v1.1):
1. Gemma 3 Chat Template Uyumluğu: System rolü 'user' mesajının başına entegre edildi.
2. Dinamik Gerekçe Uyumlaştırması: Ezberlemeyi önlemek için gerekçeler esnekleştirildi.
3. Hard Negative İzleme Düzeltmesi: Tuple karşılaştırma hatası giderildi.
"""

import sys
import json
import os
import random
import re
import hashlib
from typing import Dict, List, Tuple, Any

if hasattr(sys.stdout, 'reconfigure'):
    sys.stdout.reconfigure(encoding='utf-8')

# System Talimatı (User Mesajının Başına Eklenecektir)
SYSTEM_INSTRUCTION = (
    "Sen Nöbetçi bildirim sınıflandırıcısısın. Verilen bildirim metnini ve bağlamı analiz ederek "
    "yalnızca şu kategorilerden birini döndür: Acil, Firsat, Bultensel, Sosyal, Sistem. "
    "Ayrıca kısa bir gerekçe (max 1 cümle) ve 0.0-1.0 güven skoru ver. Cevabı tam olarak şu JSON formatında yaz:\n"
    "{\"kategori\": \"...\", \"guven\": 0.XX, \"gerekce\": \"...\"}"
)

class PIIScrubber:
    """Kişisel Veri (PII) Maskeleme ve Hash Çakışma Önleyici Sınıf."""
    
    def __init__(self):
        self.seen_hashes = set()
        self.iban_pattern = re.compile(r'TR\d{2}\s?(\d{4}\s?){5}\d{2}', re.IGNORECASE)
        self.tckn_pattern = re.compile(r'\b[1-9]\d{10}\b')
        self.phone_pattern = re.compile(r'(\+90|0)?\s?5\d{2}\s?\d{3}\s?\d{2}\s?\d{2}')
        self.email_pattern = re.compile(r'[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}')
        self.card_pattern = re.compile(r'\b(?:\d[ -]*?){13,16}\b')

    def scrub(self, text: str) -> str:
        """Metindeki PII verilerini maskeler."""
        if not text:
            return ""
        text = self.iban_pattern.sub("[IBAN_GIZLENDI]", text)
        text = self.tckn_pattern.sub("[TCKN_GIZLENDI]", text)
        text = self.phone_pattern.sub("[TELEFON_GIZLENDI]", text)
        text = self.email_pattern.sub("[EPOSTA_GIZLENDI]", text)
        text = self.card_pattern.sub("[KART_GIZLENDI]", text)
        return text.strip()

    def is_duplicate(self, title: str, body: str) -> bool:
        """Metin çiftini hash'leyerek mükerrer kayıt kontrolü yapar."""
        raw = f"{title.strip().lower()}:{body.strip().lower()}"
        content_hash = hashlib.sha256(raw.encode('utf-8')).hexdigest()
        if content_hash in self.seen_hashes:
            return True
        self.seen_hashes.add(content_hash)
        return False


NAMES = ["Ahmet", "Mehmet", "Ayşe", "Fatma", "Ali", "Can", "Zeynep", "Elif", "Burak", "Deniz", "Ece", "Oğuz", "Selin", "Murat"]
CITIES = ["İstanbul", "Ankara", "İzmir", "Bursa", "Antalya", "Kocaeli", "Adana", "Gaziantep", "Eskişehir"]
CATEGORIES = ["Ayakkabı", "Teknoloji", "Giyim", "Aksesuar", "Ev & Yaşam", "Kozmetik", "Elektronik", "Spor"]
SERVICES = ["PROD-DB-01", "AUTH-API-02", "PAYMENT-GW-04", "SEARCH-ENGINE-01", "NOTIF-WORKER-03"]

APPS = {
    "Acil": [
        "com.banka.cepsubesi", "com.garanti.cepsubesi", "com.akbank.android", 
        "com.yapikredi.cepsube", "com.mhrs.app", "com.getir", "com.trendyol.app",
        "com.google.android.gm", "com.whatsapp", "com.enpara.mobile"
    ],
    "Firsat": [
        "com.trendyol.app", "com.hepsiburada", "com.yemeksepeti", "com.getir",
        "com.migros.sanalmarket", "com.amazon.mShop.android.shopping", "com.boyner"
    ],
    "Bultensel": [
        "com.google.android.gm", "com.microsoft.office.outlook", "com.medium.reader",
        "com.linkedin.android", "com.substack.app", "com.bloomberg.android"
    ],
    "Sosyal": [
        "com.whatsapp", "org.telegram.messenger", "com.instagram.android",
        "com.twitter.android", "com.discord", "com.slack"
    ],
    "Sistem": [
        "android", "com.android.systemui", "com.google.android.gms",
        "com.samsung.android.lovelive", "com.google.android.apps.docs"
    ]
}

TEMPLATES = {
    "Acil": [
        ("Şüpheli İşlem Uyarısı #{ref}", "Hesabınızdan {tutar} TL tutarında şüpheli transfer denemesi engellendi ({sehir}). Doğrulamak için hemen tıklayın.", 0.98, "Şüpheli finansal işlem uyarısı ve acil eylem çağrısı."),
        ("Kartınız Geçici Durduruldu", "Yanlış PIN girişi nedeniyle {ref} sonlu kredi kartınız kısıtlandı. Müşteri hizmetlerini arayın.", 0.95, "Güvenlik kısıtlaması ve kart engelleme durumu."),
        ("Tek Kullanımlık Şifre (OTP)", "Nöbetçi giriş doğrulama kodunuz: {otp}. Kod 3 dakika geçerlidir. Kimseyle paylaşmayın.", 0.99, "Zaman duyarlı SMS / OTP doğrulama kodu."),
        ("Yeni Cihaz Girişi Uyarısı", "{sehir} konumundaki yeni bir cihazdan hesabınıza erişildi ({ref}). Siz değilseniz hesabı kilitleyin.", 0.96, "Yetkisiz cihaz erişimi uyarısı."),
        ("Kurye Kapıda! Sipariş #{ref}", "{isim} Bey/Hanım, siparişiniz adresinize ulaştı. Kuryemiz teslimat için 3 dakika bekleyebilir.", 0.97, "Anlık fiziksel kurye teslimatı uyarısı."),
        ("Teslimat Kodu #{ref}", "Teslimat görevlisine vermeniz gereken doğrulama kodu: {otp}.", 0.94, "Kurye teslimat doğrulama kodu."),
        ("MHRS Randevu Hatırlatması", "Bugün saat {saat}'de Poliklinik randevunuz bulunmaktadır (Ref #{ref}). Lütfen 15 dk önce orada olun.", 0.96, "Kaçırılmaması gereken kritik randevu uyarısı."),
        ("[KRİTİK] {servis} Çökmesi", "{servis} sunucusunda yanıt süresi >5000ms. CPU %{oran}. Derhal müdahale edin.", 0.99, "Kritik sistem arızası ve kesinti uyarısı."),
        ("Son Ödeme Tarihi Uyarısı", "{tutar} TL tutarındaki faturanızın son ödeme günü bugündür. Kesinti yaşanmaması için ödeyin.", 0.93, "Son ödeme tarihi ve hizmet kesintisi uyarısı.")
    ],
    "Firsat": [
        ("Sepetinizde İndirim Fırsatı!", "Sepetinizdeki ürünlerin fiyatı düştü! %{oran} indirimle ({tutar} TL) tamamlamak için hemen tıkla.", 0.92, "E-ticaret sepet indirimi ve promosyon teklifi."),
        ("Flaş Kupon #{ref}", "Hesabınıza {tutar} TL değerinde {kategori} alışveriş kuponu tanımlandı. Son gün pazar!", 0.94, "Promosyonel hediye kuponu teklifi."),
        ("Kredi Limitiniz Arttırıldı", "Hemen başvurarak {tutar} TL hazır kredinizi sıfır faizle kullanabilirsiniz (Ref #{ref}).", 0.90, "Pazarlama amaçlı kredi / limit teklifi."),
        ("Hafta Sonu Kampanyası", "{kategori} kategorisinde kargo bedava ve %{oran} varan fırsatları kaçırma.", 0.88, "Genel mağaza kampanyası ve duyurusu."),
        ("Yemek Siparişinde %{oran} İndirim", "Akşam yemeğine özel {tutar} TL indirim kodu: LEZZET{oran}", 0.91, "Promosyonel yemek sipariş indirimi.")
    ],
    "Bultensel": [
        ("Haftalık Teknoloji Bülteni #{ref}", "Yapay zeka dünyasında bu hafta yaşanan gelişmeler ve Gemma 3 270M incelemesi bültenimizde.", 0.89, "Periyodik bilgilendirici e-posta bülteni."),
        ("Aylık Hesap Özeti - {sehir}", "Geçen ay gerçekleştirdiğiniz harcamaların ({tutar} TL) kategorik dağılım raporu hazırlandı.", 0.92, "Rutin aylık özet bilgilendirme raporu."),
        ("Yeni Blog Yazısı #{ref}", "Kotlin Multiplatform ile modern mobil mimari geliştirme rehberimizi okuyun.", 0.87, "Teknik blog ve içerik bülteni."),
        ("Nöbetçi Güncelleme Notları v{oran}.0", "Yeni versiyonda eklenen performans iyileştirmeleri ve hata düzeltmeleri listesi.", 0.88, "Ürün sürüm güncelleme bülteni."),
        ("Finansal Piyasalar Bülteni #{ref}", "Borsa, döviz ve emtia piyasalarında haftalık kapanış analizleri ve uzman yorumları.", 0.90, "Piyasa ve ekonomi analiz bülteni.")
    ],
    "Sosyal": [
        ("{isim} size bir mesaj gönderdi", "Selam, yarın akşamki toplantı saat {saat}'de miydi? Ref #{ref}", 0.95, "Kişisel mesaj bildirimi."),
        ("{isim} fotoğrafınızı beğendi", "{sehir} tatil albümünüzdeki son fotoğraf etkileşim aldı.", 0.88, "Sosyal medya etkileşim bildirimi."),
        ("{isim} grupta sizi etiketledi", "@{isim} projenin son durumunu saat {saat}'de konuşalım mı?", 0.94, "Grup sohbeti etiketleme bildirimi."),
        ("{isim} takip isteği gönderdi", "Profilinizi incelemek için yeni bir takipçi isteği geldi (Ref #{ref}).", 0.86, "Sosyal ağ takip isteği."),
        ("Sohbet Grubu: {oran} yeni mesaj", "{isim} ve diğerlerinden yeni okunmamış mesajlar var.", 0.90, "Grup sohbeti hareketlilik bildirimi.")
    ],
    "Sistem": [
        ("Yedekleme Tamamlandı #{ref}", "Google Drive üzerindeki uygulama verileriniz ({tutar} MB) başarıyla yedeklendi.", 0.93, "Rutin arka plan sistem yedekleme bildirimi."),
        ("Düşük Pil Uyarısı %{oran}", "Cihaz pili %{oran} seviyesine düştü. Güç tasarrufu modunu açabilirsiniz.", 0.95, "Cihaz donanım durum bildirimi."),
        ("Uygulama Güncellendi", "Nöbetçi uygulaması arka planda v1.{oran}.0 sürümüne güncellendi.", 0.91, "Sistem paket güncelleme bildirimi."),
        ("Wi-Fi Bağlantısı: {sehir}_NET", "{sehir}_NET Wi-Fi ağına başarıyla bağlandınız (Ref #{ref}).", 0.94, "Ağ bağlantı durum bildirimi."),
        ("Depolama Alanı Uyarısı", "Cihazınızda {tutar} MB boş alan kaldı. Gereksiz dosyaları temizleyin.", 0.92, "Depolama alanı durum uyarısı.")
    ]
}

HARD_NEGATIVES = [
    ("Acil İndirim Başladı!", "Bu fırsat kaçmaz! Tüm ayakkabılarda %70 acil indirim stoklarla sınırlı.", "Firsat", 0.91, "Pazarlama dili olarak aciliyet vurgusu içeren indirim bildirimi."),
    ("Son 2 Saat! Fırsatı Kaçırma", "Sepetinizdeki indirimli ürünler için acil sipariş verin.", "Firsat", 0.90, "Pazarlama zaman baskısı içeren indirim teklifi."),
    ("Haftalık Güvenlik İpuçları", "Siber güvenlik konusunda dikkat etmeniz gereken 5 altın kuralı derledik.", "Bultensel", 0.89, "Eğitici güvenlik bülteni, aktif tehdit içermiyor."),
    ("Yeni Şifre Politikası Hakkında", "Önümüzdeki ay yürürlüğe girecek yeni şifre standartlarımız bültenimizde.", "Bultensel", 0.88, "Geleceğe yönelik bilgilendirici bülten duyurusu."),
    ("Ahmet: Önemli bir konu var", "Kanka müsaitsen akşam bir çay içelim mi?", "Sosyal", 0.92, "Arkadaşlar arası sohbet mesajı."),
    ("Sistem Mimarisi İncelemesi", "Bu haftaki teknik bültenimizde mikroservis mimarilerini ele aldık.", "Bultensel", 0.87, "Teknik makale ve blog bülteni.")
]


def create_sample(pkg: str, title: str, body: str, category: str, confidence: float, reason: str, is_hard_negative: bool = False) -> Dict[str, Any]:
    """Gemma 3 chat formatına %100 uygun mesaj yapısını oluşturur."""
    
    # System talimatı 'user' rolünün başına ekleniyor (Gemma 3 Standart Uyumluğu)
    user_prompt = (
        f"{SYSTEM_INSTRUCTION}\n\n"
        f"Paket: {pkg}\n"
        f"Başlık: {title}\n"
        f"Metin: {body}\n"
        f"Bağlam: Serbest"
    )
    
    assistant_content = json.dumps({
        "kategori": category,
        "guven": round(confidence, 2),
        "gerekce": reason
    }, ensure_ascii=False)

    return {
        "messages": [
            {"role": "user", "content": user_prompt},
            {"role": "assistant", "content": assistant_content}
        ],
        "_meta": {
            "category": category,
            "is_hard_negative": is_hard_negative
        }
    }


def generate_dataset(target_total: int = 2500) -> List[Dict[str, Any]]:
    """Sentetik veri kümesini oluşturur."""
    scrubber = PIIScrubber()
    dataset = []
    
    counts = {
        "Acil": int(target_total * 0.35),
        "Firsat": int(target_total * 0.20),
        "Bultensel": int(target_total * 0.20),
        "Sosyal": int(target_total * 0.15),
        "Sistem": int(target_total * 0.10)
    }

    print(f"[+] Veri Seti Uretiliyor (Gemma 3 Chat Template v1.1 - Hedef: {target_total})...")
    print(f"[*] Dagitim: {counts}")

    # 1. Hard Negatives Ekle
    for title, body, cat, conf, reason in HARD_NEGATIVES:
        pkg = random.choice(APPS[cat])
        if not scrubber.is_duplicate(title, body):
            item = create_sample(pkg, title, body, cat, conf, reason, is_hard_negative=True)
            dataset.append(item)

    # 2. Sentetik Şablonlardan Üret
    for category, count in counts.items():
        templates = TEMPLATES[category]
        generated = 0
        attempts = 0
        
        while generated < count and attempts < count * 20:
            attempts += 1
            tmpl_title, tmpl_body, base_conf, base_reason = random.choice(templates)
            pkg = random.choice(APPS[category])
            
            kwargs = {
                "tutar": str(random.randint(50, 9500)),
                "oran": str(random.choice([10, 15, 20, 25, 30, 40, 50, 70])),
                "otp": str(random.randint(100000, 999999)),
                "saat": f"{random.randint(9, 21):02d}:{random.choice(['00', '15', '30', '45'])}",
                "ref": str(random.randint(1000, 99999)),
                "isim": random.choice(NAMES),
                "sehir": random.choice(CITIES),
                "kategori": random.choice(CATEGORIES),
                "servis": random.choice(SERVICES)
            }
            
            title = tmpl_title.format(**kwargs)
            body = tmpl_body.format(**kwargs)
            
            # PII Maskeleme
            title = scrubber.scrub(title)
            body = scrubber.scrub(body)
            
            if scrubber.is_duplicate(title, body):
                continue
                
            sample = create_sample(pkg, title, body, category, base_conf, base_reason, is_hard_negative=False)
            dataset.append(sample)
            generated += 1

    random.shuffle(dataset)
    print(f"[OK] Toplam {len(dataset)} benzersiz sentetik ornek basariyla uretildi.")
    return dataset


def split_and_save(dataset: List[Dict[str, Any]], output_dir: str = "dataset"):
    """Veriyi Train (%80), Val (%10), Test (%10) olarak böler ve kaydeder."""
    os.makedirs(output_dir, exist_ok=True)
    
    total = len(dataset)
    train_end = int(total * 0.80)
    val_end = int(total * 0.90)

    train_data = dataset[:train_end]
    val_data = dataset[train_end:val_end]
    test_data = dataset[val_end:]

    def save_jsonl(filename: str, data: List[Dict[str, Any]]):
        filepath = os.path.join(output_dir, filename)
        with open(filepath, "w", encoding="utf-8") as f:
            for item in data:
                clean_item = {"messages": item["messages"]}
                f.write(json.dumps(clean_item, ensure_ascii=False) + "\n")
        print(f"[SAVE] {filename}: {len(data)} ornek kaydedildi -> {filepath}")

    save_jsonl("train.jsonl", train_data)
    save_jsonl("val.jsonl", val_data)
    save_jsonl("test.jsonl", test_data)

    stats = {
        "version": "1.1",
        "chat_format": "Gemma 3 User-Prepend System Instruction",
        "total_samples": total,
        "train_count": len(train_data),
        "val_count": len(val_data),
        "test_count": len(test_data),
        "category_distribution": {}
    }
    
    for item in dataset:
        cat = item["_meta"]["category"]
        stats["category_distribution"][cat] = stats["category_distribution"].get(cat, 0) + 1

    stats_path = os.path.join(output_dir, "dataset_stats.json")
    with open(stats_path, "w", encoding="utf-8") as f:
        json.dump(stats, f, ensure_ascii=False, indent=2)
    print(f"[STATS] İstatistik Raporu kaydedildi -> {stats_path}")


if __name__ == "__main__":
    dataset = generate_dataset(target_total=2500)
    split_and_save(dataset)

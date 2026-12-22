# Nöbetçi — Gizlilik ve Veri Akışı Politikası

> **Durum:** 🔴 İNSAN ONAYI BEKLİYOR — Bu belge hukuki ve güven açısından kritiktir.
> İçeriğin doğruluğunu onaylamadan bu dosyayı depoya merge etme.
>
> **Son güncelleme:** 2026-07-24
> **Sürüm:** 0.1-draft (NBT-004)

---

## Temel İlke

**Nöbetçi, bildirim içeriklerini asla cihaz dışına çıkarmaz.**

Tüm sınıflandırma, öğrenme ve özet üretimi işlemleri kullanıcının kendi cihazında gerçekleşir. Sunucuya gönderilen veri yoktur.

---

## Veri Akışı Tablosu

| Veri Türü | Cihazda mı Kalır? | Dışarı Çıkabilir mi? | Ne Zaman? | Nerede Saklanır? | Saklama Süresi |
|---|---|---|---|---|---|
| Ham bildirim metni (başlık, gövde) | ✅ Evet | ❌ Hayır, hiçbir zaman | — | Belleğe alınır, sınıflandırma sonrası silinir | Sınıflandırma süresi (~ms) |
| Bildirim metni hash'i (SHA-256) | ✅ Evet | ❌ Hayır | — | `bildirim_gecmisi` tablosu | 30 gün (kullanıcı ayarlayabilir) |
| Kaynak uygulama paket adı | ✅ Evet | ❌ Hayır | — | `bildirim_gecmisi` tablosu | 30 gün |
| Sınıflandırma kategorisi (Acil/Fırsat/…) | ✅ Evet | ❌ Hayır | — | `bildirim_gecmisi` tablosu | 30 gün |
| Güven skoru | ✅ Evet | ❌ Hayır | — | `bildirim_gecmisi` tablosu | 30 gün |
| Kullanıcı geri bildirimi (👍/👎) | ✅ Evet | ❌ Hayır | — | `geri_bildirim_kayitlari` tablosu | Kalıcı (kullanıcı silebilir) |
| VIP kişi/uygulama listesi | ✅ Evet | ⚠️ Opsiyonel | Kullanıcı açıkça iCloud/yedek senkronizasyonunu açarsa | `vip_kisiler` tablosu | Kullanıcı silene kadar |
| Uygulama ayarları (hassasiyet, özet saatleri) | ✅ Evet | ⚠️ Opsiyonel | Kullanıcı açıkça yedekleme açarsa | `tercihler` tablosu | Kullanıcı silene kadar |
| Özet metni | ✅ Evet | ❌ Hayır | — | `ozet_kayitlari` tablosu (şifreli) | 7 gün |
| Yerel kullanım istatistikleri (doğruluk yüzdesi vb.) | ✅ Evet | ❌ Hayır | — | `analytics` tablosu | 90 gün |
| LLM model dosyası | ✅ Evet | — | İlk kurulumda internetten indirilir, sonra yerel | Uygulama veri dizini | Uygulama güncellenene kadar |
| Crash/hata raporu | ❌ Hayır | ⚠️ Opsiyonel | Kullanıcı onaylarsa Firebase Crashlytics (v2 planı) | — | — |

---

## Kesinlikle Dışarı Çıkmayan Veriler

Aşağıdaki veriler **hiçbir koşulda**, hiçbir üçüncü tarafa, hiçbir sunucuya iletilmez:

- ❌ Bildirim içeriği (başlık, gövde metni veya bunların türevi)
- ❌ Bildirim gönderen kişi/hesap adı
- ❌ Sınıflandırma sonuçları
- ❌ Kullanıcı geri bildirimleri
- ❌ Yerel öğrenme ağırlıkları (kişisel heuristikler)
- ❌ Takvim verileri (sadece `BaglamDurumu` çıkarımı için kullanılır, saklanmaz)
- ❌ Konum verisi (kullanılmaz)
- ❌ Kişi listesi (VIP seçimi için rehbere erişim olabilir ama içerik saklanmaz, sadece seçilen VIP isimleri)

---

## Opsiyonel Senkronizasyon (Kullanıcı Kontrolünde)

Aşağıdaki veriler **yalnızca** kullanıcı açıkça aktive ederse senkronize edilebilir:

| Veri | Senkronizasyon Mekanizması | Varsayılan Durum |
|---|---|---|
| VIP listesi | iOS: iCloud CloudKit / Android: Google Drive Backup | **KAPALI** |
| Uygulama tercihleri | iOS: iCloud CloudKit / Android: Google Drive Backup | **KAPALI** |
| Crash raporları (v2) | Firebase Crashlytics (bildirim içeriği içermez) | **KAPALI** |

> **Önemli:** Senkronizasyon aktive edilse bile bildirim içeriği, hash'leri veya sınıflandırma geçmişi **asla** senkronize edilmez.

---

## Yerel Depolama Güvenliği

| Platform | Şifreleme Yöntemi |
|---|---|
| Android | Android Keystore + EncryptedSharedPreferences / Room encrypted (API 23+) |
| iOS | iOS Data Protection (FileProtectionType.complete) + Keychain |

Veritabanı dosyası (SQLDelight) her iki platformda da sistem düzeyinde şifreleme altında saklanır.

---

## Kullanıcı Hakları ve Veri Silme

Kullanıcı uygulama içinden şunları yapabilir:

- **Tüm geçmişi sil:** `bildirim_gecmisi` + `ozet_kayitlari` tablolarını temizler.
- **Öğrenme verilerini sıfırla:** `geri_bildirim_kayitlari` tablosunu siler, heuristikler fabrika ayarlarına döner.
- **VIP listesini temizle:** `vip_kisiler` tablosunu siler.
- **Uygulamayı sil:** Tüm yerel veri OS tarafından kaldırılır (iCloud sync aktifse iCloud verisini ayrıca silmek kullanıcının sorumluluğundadır).

---

## İzin Gerekçeleri

| İzin | Gerekçe | Alternatif Olmaksızın Çalışır mı? |
|---|---|---|
| `BIND_NOTIFICATION_LISTENER_SERVICE` | Bildirimleri okuyup sınıflandırabilmek için | Hayır — uygulamanın temel işlevi bu izne dayanır |
| `READ_CONTACTS` (opsiyonel) | VIP listesi kurulurken rehberden kişi seçimi için | Evet — kullanıcı VIP'leri manuel yazabilir |
| `READ_CALENDAR` (opsiyonel) | BaglamDurumu tespiti için (toplantı zamanı?) | Evet — bu sensör olmadan BaglamDurumu çalışmaz ama diğer özellikler etkilenmez |
| `RECEIVE_BOOT_COMPLETED` | Cihaz açıldıktan sonra servisi yeniden başlatmak için | Hayır — yoksa uygulama yeniden başlatılmadan bildirim izlemesi durur |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Arka plan servisi Android'in pil optimizasyonu tarafından öldürülmesin | Hayır — yoksa bildirim izleme güvenilir olmaz |

---

## Google Play / App Store Uyumluluk Notları

### Android — Bildirim Dinleyici İzni
Google Play, `BIND_NOTIFICATION_LISTENER_SERVICE` kullanan uygulamalar için ek inceleme uygular. Store listing'de şu bilgiler açıkça belirtilmelidir:
- İznin **neden** gerektiği (bildirim sınıflandırması)
- Bildirim içeriğinin **cihaz dışına çıkmadığı**
- Kullanıcının istediği zaman izni iptal edebileceği

### iOS — Yanlış Konumlandırma Riski
iOS sürümünde "bildirim içeriğini okur" gibi bir iddia **asla** yapılmamalıdır; bu hem teknik olarak yanlış hem de App Store reddi riskidir. iOS sürümünün değer önerisi: "Apple'ın bildirim önceliklendirmesini senin tercihlerine göre yönetir."

---

## KVKK / GDPR Değerlendirmesi

Tüm kişisel veri işleme cihaz üzerinde gerçekleştiğinden ve sunucuya iletilmediğinden, geleneksel anlamda "veri sorumlusu/işleyeni" ilişkisi oluşmaz. Bununla birlikte:

- Uygulama içi gizlilik politikası metni sağlanmalıdır.
- Kullanıcıya "tüm verilerimi sil" seçeneği sunulmalıdır (yukarıda belirtilmiştir).
- iOS'ta App Privacy Nutrition Label doğru doldurulmalıdır ("Data Not Collected" veya yalnızca kullanıcı tarafından sağlanan ve cihazda kalan kategoriler).

---

## Onay Kayıtları

| Tarih | Onaylayan | Versiyon | Notlar |
|---|---|---|---|
| *Bekliyor* | — | 0.1-draft | İlk taslak — NBT-004 çıktısı |
| | | | |

> 🔴 **Bu tablo doldurulmadan belgeyi "onaylandı" olarak işaretleme.**

---

*Bu belge NBT-004 kapsamında oluşturulmuştur. Hukuki gözden geçirme ve kullanıcıya sunulacak final metin için bir avukattan görüş alınması önerilir.*

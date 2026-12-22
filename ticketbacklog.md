# Bildirim AI Ajanı İçin Ticket Backlog

Bu doküman, önceki mimari planı (`plan.md`) atomik görevlere bölerek Antigravity veya benzeri bir kodlama ajanına doğrudan verilebilecek formata dönüştürür.

## Nasıl Kullanılır
- Ticket'ları **sırayla** ver, tamamını tek seferde yapıştırma. Bir fazın ticket'ları bitmeden sonrakine geçme.
- 🔴 **İNSAN ONAYI GEREKLİ** etiketli ticket'larda ajanın çıktısını **sen** gözden geçirmeden bir sonraki ticket'a geçme.
- 🔍 **ÖNCE ARAŞTIR** etiketli ticket'larda ajana, koda başlamadan önce güncel API/kütüphane durumunu kendisinin araştırmasını açıkça söyle (bu alanlar hızlı değişiyor, senin verdiğin bilgi eskimiş olabilir).
- Her ticket'ın sonunda "Kabul Kriteri" var — ajana bunu da yapıştır, işini buna göre kendi kendine doğrulaması için.

---

## FAZ 0 — Kurulum

**NBT-001: KMP proje iskeleti**
> Kotlin Multiplatform Mobile projesi oluştur. Modüller: `shared/domain`, `shared/classification`, `shared/ai-inference`, `shared/data`, `shared/rules-engine`, `shared/digest`, `shared/analytics-privacy`, `androidApp`, `iosApp`. Gradle version catalog (`libs.versions.toml`) kullan. `shared` modüllerinin hiçbiri Android/iOS SDK'sına bağımlı olmamalı.
- **Kabul kriteri:** Tüm modüller boş de olsa derlenmeli (`./gradlew build`). `shared/domain` içinde herhangi bir `android.*` veya `platform.*` import'u OLMAMALI.

**NBT-002: CI/CD iskeleti**
> GitHub Actions ile: her PR'da `commonTest` çalıştır, Android debug build al, iOS simulator build dene (macOS runner gerektirir).
- **Kabul kriteri:** Boş bir test bile olsa CI yeşil dönmeli; pipeline üç adımı da (test/android build/ios build) ayrı job olarak göstermeli.

**NBT-003: Kod stili ve statik analiz**
> ktlint veya detekt ekle, tüm modüllere uygula.
- **Kabul kriteri:** `./gradlew ktlintCheck` (veya detekt) hatasız çalışmalı.

**NBT-004: Gizlilik veri akışı dokümantasyonu** 🔴 İNSAN ONAYI GEREKLİ
> `PRIVACY_DATA_FLOW.md` dosyası oluştur: hangi veri cihazdan hiç çıkmıyor, hangisi (ve ne zaman) senkronize olabiliyor, tablo halinde.
- **Kabul kriteri:** İçerik netliği insan tarafından onaylanmalı — bu bir hukuki/güven belgesi, otomatik "geçti" sayılamaz.

---

## FAZ 1 — Domain Katmanı

**NBT-005: Çekirdek veri sınıfları**
> `shared/domain` içinde: `BildirimOlayi`, `Kategori` (enum: Acil, Firsat, Bultensel, Sosyal, Sistem), `SiniflandirmaSonucu`, `KullaniciGeriBildirimi`, `VipKisi`, `AcilDurumKurali`, `BaglamDurumu` (enum: Odaklanmis, Suruş, Toplanti, Serbest) veri sınıflarını tanımla.
- **Kabul kriteri:** Her sınıf için birim test (en az serialize/deserialize doğruluğu) yazılmış olmalı. `BildirimOlayi` ham bildirim metnini DEĞİL, hash + meta veri tutmalı (alan adlarını buna göre tasarla).

**NBT-006: Repository arayüzleri**
> `BildirimRepository`, `TercihRepository`, `GeriBildirimRepository`, `OzetRepository` interface'lerini `shared/domain` içinde tanımla (implementasyon yok, sadece sözleşme).
- **Kabul kriteri:** Interface'ler platform bağımsız, suspend fonksiyonlarla (coroutines) tasarlanmış olmalı.

**NBT-007: SQLDelight şeması**
> `shared/data` içinde SQLDelight ile `bildirim_gecmisi`, `geri_bildirim_kayitlari`, `vip_kisiler`, `kurallar`, `ozet_kayitlari` tablolarını tanımla. Ham bildirim metni kalıcı tabloya YAZILMAMALI — sadece kategori + hash + zaman damgası.
- **Kabul kriteri:** Migration dosyası dahil şema derlenebilmeli; repository implementasyonları NBT-006'daki arayüzleri karşılamalı; birim testte "ham metin sütunu yok" kontrolü olmalı.

---

## FAZ 2 — Android Bildirim Erişim Katmanı

**NBT-008: NotificationListenerService kurulumu**
> Manifest'e servisi ekle, `BIND_NOTIFICATION_LISTENER_SERVICE` iznini tanımla. `onNotificationPosted`/`onNotificationRemoved` metodlarını implemente et.
- **Kabul kriteri:** Test cihazında/emülatörde gerçek bir bildirim geldiğinde servis tetiklenip log basmalı (manuel doğrulama gerekir, ajan bunu otomatik test edemez — sen kontrol et).

**NBT-009: Bildirim → domain model mapper**
> `StatusBarNotification`'dan `BildirimOlayi`'na dönüştüren mapper yaz (androidMain içinde, commonMain'e sızıntı olmadan).
- **Kabul kriteri:** Paket adı, başlık, gövde hash'i, kategori bilgisi doğru eşleniyor mu birim testle doğrulanmalı.

**NBT-010: Onboarding — bildirim erişim izni akışı**
> Kullanıcıyı Ayarlar > Bildirim Erişimi ekranına yönlendiren, izin durumunu kontrol eden bir onboarding ekranı (Compose).
- **Kabul kriteri:** İzin verilmemişse uygulama arka plan işlemeye başlamamalı; izin durum değişikliği gerçek zamanlı algılanmalı.

**NBT-011: Arka plan işleme kuyruğu**
> WorkManager veya foreground service ile bildirim geldiğinde sınıflandırma pipeline'ını tetikleyen kuyruk mekanizması kur. Pil optimizasyonu istisnası isteme akışını ekle.
- **Kabul kriteri:** Uygulama arka plandayken (ekran kapalı, 30+ dk) gelen bildirim hâlâ işleniyor mu — bunu gerçek cihazda 24 saatlik testle sen doğrula (🔴 İNSAN ONAYI GEREKLİ, otomatik test yetersiz).

**NBT-012: Bildirim eylem yeniden yazımı**
> Kullanıcı "ertele/bültene al" dediğinde orijinali `cancelNotification()` ile kaldırıp kendi bekleme havuzu bildirimine taşı; orijinal `Notification.Action`'ları koru.
- **Kabul kriteri:** Bankacılık örneği gibi aksiyon butonlu bir bildirim ertelendiğinde, tekrar gösterildiğinde aksiyon butonu hâlâ çalışıyor olmalı.

---

## FAZ 3 — Yerel LLM Entegrasyonu 🔍 ÖNCE ARAŞTIR (tüm faz)

**NBT-013: Runtime/model kararı** 🔍 ÖNCE ARAŞTIR + 🔴 İNSAN ONAYI GEREKLİ
> Ajana: "Kodlamaya başlamadan önce Android ve iOS için güncel cihaz-içi LLM çalıştırma seçeneklerini araştır (ML Kit GenAI, MediaPipe LLM Inference API, llama.cpp/GGUF, Core ML, Apple Foundation Models, MLX). Model boyutu <500MB, quantization desteği, NPU/Neural Engine kullanımı kriterlerine göre bir öneri raporu yaz — henüz kod yazma."
- **Kabul kriteri:** Rapor, en az iki alternatifi karşılaştırmalı ve gerekçeli bir öneri sunmalı. Bu seçimi SEN onaylamadan sıradaki ticket'a geçme.

**NBT-014: `LlmEngine` expect/actual arayüzü**
> `shared/ai-inference` içinde `expect class LlmEngine { suspend fun siniflandir(metin: String, baglam: BaglamDurumu): SiniflandirmaSonucu }` tanımla. NBT-013'te onaylanan runtime ile Android/iOS actual implementasyonlarını yaz.
- **Kabul kriteri:** Sahte (mock) bir metinle uçtan uca çağrı yapılıp kategori + güven skoru + gerekçe metni dönmeli.

**NBT-015: Katman 1 — hızlı heuristik filtre**
> `shared/classification` içinde LLM çağırmadan çalışan kural tabanlı ön filtre: gönderen geçmişi, açılma oranı gibi sinyallere göre hızlı kategori tahmini.
- **Kabul kriteri:** Bu katman LLM'e HİÇ erişmemeli (bağımlılık grafiğinde `ai-inference` modülüne referans olmamalı); milisaniyeler içinde sonuç dönmeli (birim testte süre ölçülmeli).

**NBT-016: Katman 2 — belirsiz durumlarda LLM'e devretme**
> Katman 1 güven skoru eşik altındaysa (örn. %70 altı) Katman 2'yi (NBT-014'teki `LlmEngine`) tetikleyen orkestrasyon mantığını yaz.
- **Kabul kriteri:** Sentetik test setinde bildirimlerin yalnızca ~%10-15'i Katman 2'ye düşmeli — bu oran birim testte doğrulanmalı.

**NBT-017: Sentetik test seti ve doğruluk regresyon testi**
> Banka, e-ticaret, sosyal medya, mesajlaşma örneklerinden oluşan bir test seti oluştur; her model/kural değişikliğinde doğruluk, yanlış pozitif/negatif oranını ölçen otomatik test.
- **Kabul kriteri:** Test seti CI'da çalışmalı; doğruluk oranı ve confusion matrix rapor olarak üretilmeli.

**NBT-018: Model indirme ve güncelleme mekanizması**
> Model dosyasını uygulama paketine gömmek yerine ilk açılışta indirilen ayrı asset olarak tasarla.
- **Kabul kriteri:** Uygulama boyutu model dahil edilmeden ölçülmeli; indirme başarısız olursa Katman 1'e (LLM'siz) düşen bir fallback davranışı olmalı.

---

## FAZ 4 — Kişiselleştirme

**NBT-019: Geri bildirim UI'ı**
> Her bildirim kartında 👍/👎 + "düzelt" aksiyonu; `GeriBildirimRepository`'ye yazma.
- **Kabul kriteri:** Geri bildirim verildiğinde veritabanına doğru kayıt düşüyor mu birim/entegrasyon testiyle doğrulanmalı.

**NBT-020: Hafif online-learning mekanizması**
> Gönderen bazlı güven skorunu her geri bildirimle küçük adımlarla güncelleyen ağırlıklı ortalama/Bayesian yaklaşım (Katman 1 içinde).
- **Kabul kriteri:** Aynı gönderenden art arda 5 "yanlış" geri bildirimi sonrası, o göndericinin varsayılan kategori tahmini değişmeli — bunu gösteren bir test yaz.

**NBT-021: Kişiselleşme etkisi gösterimi**
> "Son 2 haftada doğruluk %X'ten %Y'ye çıktı" gibi bir özet ekranı (gerçek geri bildirim verilerinden hesaplanan).
- **Kabul kriteri:** Sahte veri değil, gerçek `geri_bildirim_kayitlari` tablosundan hesaplanmalı.

---

## FAZ 5 — VIP ve Acil Durum Güvenlik Ağı 🔴 İNSAN ONAYI GEREKLİ (tüm faz)

**NBT-022: VIP kişi/uygulama listesi**
> Rehberden veya manuel seçimle 3-5 "her koşulda geç" kişi/uygulama ayarı; bu liste Katman 1'den ÖNCE kontrol edilmeli.
- **Kabul kriteri:** VIP eşleşmesi olan bir bildirim, hiçbir sınıflandırma beklenmeden anında geçmeli (gecikme testte ölçülmeli, ~0ms hedef).

**NBT-023: Acil durum dil kalıbı ön-filtresi**
> LLM'e gitmeden önce çalışan, acil durum ifadelerini tespit eden hızlı bir ön-filtre (İki seviyeli Tier 1 / Tier 2 mimarisi ve Token/N-Gram Fuzzy Matching).
- **Kabul kriteri:** 🔴 Bu ticket'ın test seti SEN tarafından (ajan değil) gözden geçirilmeli — yanlış negatif oranı sıfıra yakın olmalı, bunu doğrulayacak insan yargısı gerekli, otomatik "test geçti" yeterli değil.

**NBT-023b: Türkçe Morfoloji & Çekim Eki Stemmer Entegrasyonu (Zemberek-NLP Araştırması)**
> Türkçe eklemeli dil yapısından kaynaklanan çekim eki varyasyonlarını (örn. hastaneye, kedim, yangında, polisler) kök kelimelerle eşleştirmek içinhafif Türkçe morfoloji / kök bulucu araştırması ve entegrasyonu.
- **Kabul kriteri:** Zemberek-NLP veya benzeri Android/KMP uyumlu hafif stemmer incelenmeli, çekim ekli kelimelerin köklerini doğru çıkardığı doğrulanmalı.


- [x] **NBT-024: Katman sıralaması garantisi**
> VIP ve acil durum katmanlarının bağlamsal ertelemeden ÖNCE çalıştığını garanti eden orkestrasyon testi.
- **Kabul kriteri:** VIP/acil işaretli bir bildirim, "odaklanmış" bağlam durumunda dahi ertelenmemeli — bunu kanıtlayan entegrasyon testi olmalı. (KatmanSiralamasiGarantisiTest doğrulandı)

- [x] **NBT-025: Bağlamsal erteleme motoru**
> Sensör (ivmeölçer, ön plan uygulaması) ve takvim verisinden `BaglamDurumu` hesaplayan mantık.
- **Kabul kriteri:** Takvimde "5 dk sonra toplantı" veya devam eden bir takvim etkinliği varsa `BaglamDurumu.TOPLANTI`; DND/Odak modu aktifse veya oyun/video gibi tam ekran bir uygulama açıksa `BaglamDurumu.ODAKLANMIS`; sürüş tespiti (veya yüksek ivme/hız) varsa `BaglamDurumu.SURUS`; aksi takdirde `BaglamDurumu.SERBEST` dönmeli. (BaglamEngine & BaglamEngineTest doğrulandı)

---

## FAZ 6 — Özet Bildirimleri

- [x] **NBT-026: Gruplama algoritması**
> Bültensel kategorideki bildirimleri kaynak uygulama ve konuya göre grupla. (OzetGruplayici & OzetGruplayiciTest doğrulandı)
- [x] **NBT-027: Şablon + LLM hibrit özet metni**
> Sayısal kısım şablonla, anlatı kısmı LLM ile üretilsin. (HibritOzetUretici & Halüsinasyon Kontrolü HibritOzetUreticiTest doğrulandı)
- [x] **NBT-028: Zamanlama (WorkManager/BGTaskScheduler)**
> Özet bülteninin periyodik arka plan zamanlamasını sağlayan altyapı. (OzetZamanlayici, AndroidOzetZamanlayici, OzetBultenWorker & OzetZamanlayiciTest doğrulandı)
- [x] **NBT-029: Aksiyon buton/deep link entegrasyonu**
- **Kabul kriteri (hepsi için):** Belirlenen saatte özet bildirimi tetiklenmeli, içindeki her öğe doğru deep link'e sahip olmalı (`nobetci://bulten/{bultenId}`, `nobetci://app/{paketAdi}`, `nobetci://bulten/{bultenId}?item={bildirimId}`), LLM üretimi şablon verisiyle çelişmemeli (halüsinasyon kontrolü — sayılar şablondan gelmeli, LLM'in uydurmasına izin verilmemeli). (DeepLinkGenerator & DeepLinkGeneratorTest doğrulandı)

---

## FAZ 7 — iOS Orkestrasyon Katmanı

- [x] **NBT-030: Notification Service Extension**
- **Kabul kriteri:** Store açıklamasında veya kod içi metinlerde "bildirim içeriğini okur" gibi bir iddia OLMAMALI (bu teknik olarak yanlış ve App Store reddi riski taşır). Tüm işlemler cihaz içi (on-device) anlık metadata işleme ve hash filtreleme üzerine kurulmalı. (IosNotificationProcessor & IosNotificationProcessorTest doğrulandı)

- [x] **NBT-031: Focus Filters / Shortcuts entegrasyonu**
- **Kabul kriteri:** Store açıklamasında veya kod içi metinlerde "bildirim içeriğini okur" gibi bir iddia OLMAMALI (bu teknik olarak yanlış ve App Store reddi riski taşır). Tüm işlemler cihaz içi (on-device) anlık metadata işleme ve hash filtreleme üzerine kurulmalı. (IosFocusFilterBridge, IosShortcutHandler & IosFocusFilterBridgeTest doğrulandı)

---

- [x] **NBT-032 — NBT-036:** Ana ekranlar (bildirim havuzu, Fırsat Radarı, Günlük Özet, Ayarlar, VIP liste yönetimi) — Compose Multiplatform ile.
- **Kabul kriteri:** Her ekran hem Android hem iOS'ta render olmalı; her sınıflandırma sonucunun yanında gerekçe metni gösterilmeli (Bölüm 6.3 gereksinimi). (BildirimHavuzuScreen, FirsatRadariScreen, GunlukOzetScreen, VipManagementScreen, AyarlarVeBaglamScreen ve NobetciAppNavigation ile doğrulandı)

---

## Sürekli / Faz-bağımsız Ticket'lar

**NBT-037: Pil profilleme raporu** 🔴 İNSAN ONAYI GEREKLİ
> Her büyük sürüm öncesi Android Studio Profiler / Xcode Instruments ile 24 saatlik pil testi.
- **Kabul kriteri:** Ajan bir rapor şablonu hazırlayabilir ama gerçek ölçümü SEN yapmalısın — fiziksel cihaz gerektirir.

**NBT-038: Google Play bildirim erişim izni başvuru metni**
> Store listing + in-app açıklama, iznin neden gerekli olduğunu şeffaf anlatmalı.
- **Kabul kriteri:** 🔴 Gönderim öncesi sen onaylamalısın; Google incelemesi gecikmeye yol açabilir, bunu zaman planına ekle.

---

## Ajana Verirken Hatırlatma Notu (her seferinde başa ekle)

> "Bu bir mobil (KMP) proje. `shared` modülleri platform bağımsız olmalı, Android/iOS SDK importu içermemeli. Emin olmadığın veya hızlı değişen bir API/kütüphane söz konusu olduğunda (özellikle cihaz-içi LLM runtime'ları) kod yazmadan önce güncel durumu araştır, tahminde bulunma. Pil tüketimi ve gerçek cihaz davranışı gerektiren konularda 'test ettim, çalışıyor' deme — bunun yerine 'şu şekilde manuel test edilmeli' diye belirt, çünkü bunları sen doğrulayamıyorsun."
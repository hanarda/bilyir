# "Nöbetçi" — Kotlin Multiplatform Geliştirme Planı
### Cihaz İçi AI Tabanlı Bildirim Sınıflandırıcı ve Odak Koruyucu

---

## 0. Önce Netleştirilmesi Gereken Temel Karar

KMP'ye girmeden önce şunu kabul etmen gerekiyor: **bu ürünün iki platformdaki gerçekliği eşit değil.**

- **Android:** `NotificationListenerService` API'si sayesinde diğer uygulamaların bildirim içeriğini (başlık, metin, gönderen paketi) okuyabilirsin. Vizyonun %100'ü burada uygulanabilir.
- **iOS:** Apple, üçüncü parti uygulamaların diğer uygulamaların bildirim içeriğini okumasına izin **vermiyor**. Bu teknik bir eksiklik değil, kasıtlı bir sandbox sınırı. Bunu KMP ile de aşamazsın.

Bu yüzden plan, KMP'yi "iş mantığını paylaş, platform erişimini ayır" felsefesiyle kurguluyor:
- **Paylaşılan (commonMain):** Sınıflandırma motoru, kural motoru, veri modeli, kişiselleştirme mantığı, özet üretim mantığı, LLM inference arayüzü (expect/actual arkasında).
- **Android'e özel:** Bildirim dinleyici servisi, gerçek zamanlı sınıflandırma, tam vizyon.
- **iOS'a özel:** Notification Service Extension (kendi uygulamana gelen push bildirimlerini zenginleştirebilirsin) + Focus Filters/Shortcuts entegrasyonu ile "orkestrasyon katmanı". iOS'ta ürünü "diğer uygulamaların bildirimini okuyan" değil, "senin kendi push'larını ve Apple'ın native önceliklendirmesini yöneten" bir asistan olarak konumlandırıyoruz.

Bu ayrımı en baştan netleştirmezsen, iOS tarafında ay sonunda "bu zaten yapılamıyormuş" şokunu yaşarsın. Aşağıdaki plan bunu Faz 1'den itibaren hesaba katıyor.

---

## 1. Genel Mimari Şeması

```
                        ┌─────────────────────────────┐
                        │        commonMain (KMP)      │
                        │  - Domain modelleri          │
                        │  - Sınıflandırma motoru       │
                        │  - Kural / VIP / Acil motoru  │
                        │  - Kişiselleştirme (feedback) │
                        │  - Özet üretim mantığı        │
                        │  - Repository arayüzleri      │
                        │  - LLM Inference arayüzü      │
                        │    (expect class)             │
                        └───────────┬─────────────────┘
                                    │
                 ┌──────────────────┴───────────────────┐
                 │                                        │
        ┌────────▼─────────┐                   ┌─────────▼─────────┐
        │   androidMain      │                   │      iosMain        │
        │ - NotificationListener            │ - Notification Service
        │   Service                          │   Extension
        │ - LLM actual (MediaPipe /         │ - LLM actual
        │   ML Kit GenAI / llama.cpp)       │   (Core ML / MLX)
        │ - WorkManager (arka plan)         │ - BGTaskScheduler
        │ - Sensör erişimi                  │ - Focus Filter API
        │ - Compose UI (Android)            │ - SwiftUI/Compose UI
        └───────────────────┘                   └────────────────────┘
```

**Kural:** commonMain hiçbir zaman platform SDK'sına doğrudan bağımlı olmayacak. Her platform özgü yetenek (bildirim erişimi, sensör, LLM runtime) `expect/actual` ile soyutlanacak.

---

## 2. Modül Yapısı (Proje İskeleti)

Projeyi tek modülde büyütmek yerine baştan modüler kur — ileride test edilebilirlik ve derleme süresi için kritik.

1. **`:shared:domain`** — Saf Kotlin. Bildirim, Kategori, Kural, KullanıcıTercihi gibi veri sınıfları. Hiçbir bağımlılık yok (framework-free).
2. **`:shared:classification`** — Sınıflandırma motoru arayüzleri, katmanlı model mantığı (Katman 1/2/3 orkestrasyonu), skorlama algoritmaları.
3. **`:shared:ai-inference`** — `expect class LlmEngine` tanımı burada. Actual implementasyonlar `androidMain`/`iosMain` içinde.
4. **`:shared:data`** — SQLDelight tabanlı yerel veritabanı şeması, repository implementasyonları, tercih senkronizasyon mantığı (yalnızca ayarlar, asla içerik).
5. **`:shared:rules-engine`** — VIP listesi, acil durum anahtar kelime tespiti, bağlamsal erteleme kararları.
6. **`:shared:digest`** — Sabah/akşam özet metni oluşturma mantığı, gruplama algoritmaları.
7. **`:androidApp`** — NotificationListenerService, Compose Multiplatform UI, WorkManager job'ları, Android'e özel sensör okuma.
8. **`:iosApp`** — Notification Service Extension, Compose Multiplatform (veya SwiftUI köprüsü), Focus/Shortcuts entegrasyonu.
9. **`:shared:analytics-privacy`** — Yerel kullanım istatistikleri (haftalık rapor için), tamamen cihaz üzerinde tutulan metrikler.

Bu bölünme sayesinde, örneğin sınıflandırma motorunu Android'de gerçek verilerle test edip, aynı test setini iOS'ta da (farklı LLM engine ile) çalıştırabilirsin.

---

## 3. Faz 0 — Kurulum ve Altyapı (1-2 hafta)

**Adım 3.1 — Ortam kurulumu**
- Kotlin Multiplatform Mobile plugin, en güncel Kotlin sürümü (K2 compiler ile).
- Compose Multiplatform'u UI katmanı için kur (Android + iOS'ta paylaşılan UI, gerekirse iOS'ta native SwiftUI parçalarıyla karışık kullanım).
- Gradle version catalog (`libs.versions.toml`) ile bağımlılık yönetimini baştan merkezi hale getir.

**Adım 3.2 — CI/CD iskeleti**
- GitHub Actions (veya tercih ettiğin CI) ile: Android debug build, iOS simulator build, commonMain unit testleri her PR'da otomatik çalışsın.
- KMP'de iOS build'i macOS runner gerektirir — bunu baştan bütçelemen lazım (Mac runner maliyeti).

**Adım 3.3 — Kod stili ve statik analiz**
- ktlint veya detekt'i commonMain ve platform modüllerine uygula.
- `expect/actual` eşleşmelerinin eksik olup olmadığını derleme zamanında yakalayan bir kontrol ekle (KMP bunu zaten derlemede yapar ama CI'da açıkça görünür kıl).

**Adım 3.4 — Gizlilik-öncelikli veri politikasını dokümante et**
- Daha ilk satır kod yazılmadan, "hangi veri cihazdan çıkar, hangisi çıkmaz" tablosunu yaz. Bu, hem Google Play / App Store inceleme sürecinde hem de KVKK/GDPR uyumunda sana zaman kazandıracak. (Bkz. Bölüm 13.)

---

## 4. Faz 1 — Domain Katmanı ve Veri Modeli (1-2 hafta)

**Adım 4.1 — Çekirdek veri sınıflarını tasarla (`:shared:domain`)**
- `BildirimOlayi` (kaynak paket adı, başlık, gövde metni özeti — ham metin değil, hash + kategori tutulacak şekilde tasarla, gizlilik için).
- `Kategori` enum: Acil, Fırsat, Bültensel, Sosyal, Sistem.
- `SiniflandirmaSonucu` (kategori, güven skoru, gerekçe metni, hangi katmanın karar verdiği).
- `KullaniciGeriBildirimi` (orijinal sınıflandırma, kullanıcı düzeltmesi, zaman damgası).
- `VipKisi`, `AcilDurumKurali`, `BaglamDurumu` (o an: odaklanmış/sürüş/serbest).

**Adım 4.2 — Repository arayüzlerini tanımla (interface'ler burada, implementasyon `:shared:data`'da)**
- `BildirimRepository`, `TercihRepository`, `GeriBildirimRepository`, `OzetRepository`.

**Adım 4.3 — SQLDelight şemasını kur**
- Neden SQLDelight: KMP'de hem Android hem iOS'ta çalışan, tip güvenli SQL katmanı. Room henüz KMP'de SQLDelight kadar olgun değil (bunu proje başlarken tekrar kontrol et, hızlı gelişen bir alan).
- Tablolar: `bildirim_gecmisi`, `geri_bildirim_kayitlari`, `vip_kisiler`, `kurallar`, `ozet_kayitlari`.
- **Kritik tasarım kararı:** Ham bildirim metni veritabanında ne kadar süre tutulacak? Öneri: sınıflandırma için işlendikten sonra ham metni sil, sadece kategori + meta veri + (kullanıcı isterse) kısa özet tut. Bu hem gizlilik hem depolama için doğru.

---

## 5. Faz 2 — Android Bildirim Erişim Katmanı (2-3 hafta)

**Adım 5.1 — NotificationListenerService kurulumu**
- Manifest'te servisi tanımla, `BIND_NOTIFICATION_LISTENER_SERVICE` izni ekle.
- Kullanıcıyı Ayarlar > Bildirim Erişimi ekranına yönlendiren onboarding akışını tasarla (bu izin, kullanıcı tarafından manuel olarak Ayarlar'dan verilmesi gereken hassas bir izindir — Google Play bu izni kullanan uygulamalar için ek inceleme yapar, bunu Bölüm 13'te detaylandırıyoruz).

**Adım 5.2 — Bildirim olaylarını yakalama ve normalize etme**
- `onNotificationPosted` içinde gelen `StatusBarNotification`'dan paket adı, başlık, metin, kategori (Android'in kendi `NotificationCompat.CATEGORY_*` bilgisi varsa) çıkar.
- Bunu commonMain'deki `BildirimOlayi` modeline dönüştüren bir mapper yaz — bu mapper androidMain'de yaşar ama çıktısı platform bağımsızdır.

**Adım 5.3 — Arka plan işleme kuyruğu**
- WorkManager veya Kotlin Coroutines + foreground service kombinasyonuyla, bildirim geldiği anda sınıflandırma pipeline'ını tetikle.
- Pil optimizasyonu için: doze mode ve battery optimization exemption gereksinimlerini en baştan tasarla, kullanıcıya neden bu izne ihtiyaç duyduğunu şeffaf şekilde anlat (yoksa Android sistemi arka plan servisini öldürür).

**Adım 5.4 — Bildirim eylemlerini geri yazma**
- Kullanıcı bir bildirimi "ertele" veya "bültene al" dediğinde, orijinal bildirimi `cancelNotification()` ile kaldırıp kendi uygulamanın kontrolündeki bir "bekleme havuzu" bildirimine taşı.
- Orijinal bildirimin eylemlerini (örn. bankanın "Öde" butonu) kaybetmeden yeniden oluşturabilmek için `Notification.Action` nesnelerini koru ve yeniden postala.

---

## 6. Faz 3 — Yerel LLM Entegrasyonu (En Kritik ve En Riskli Faz — 3-4 hafta)

**Adım 6.1 — Model ve runtime seçimini netleştir (proje başlamadan hemen önce güncel durumu tekrar araştır, bu alan hızlı değişiyor)**
- Android tarafı seçenekleri: Google'ın ML Kit GenAI API'leri, MediaPipe LLM Inference API (Gemma/Phi türevi küçük modellerle), veya llama.cpp'nin Android JNI bağlantısı ile GGUF quantize modeller.
- iOS tarafı seçenekleri: Apple'ın Foundation Models framework'ü (cihaz üzerindeki Apple Intelligence modeline erişim, iOS 26+), veya Core ML'e dönüştürülmüş küçük bir model, veya MLX (Apple Silicon için optimize).
- **Karar kriteri:** Model boyutu (500MB altı tercih edilir), quantization desteği (INT4/INT8), inference hızı (bildirim başına 200ms altı hedef), NPU/Neural Engine kullanımı.

**Adım 6.2 — `expect/actual` LLM arayüzünü tasarla**
- `:shared:ai-inference` içinde soyut arayüz: `suspend fun siniflandir(metin: String, baglam: BaglamDurumu): SiniflandirmaSonucu`.
- Bu arayüzün arkasında Android'de MediaPipe/llama.cpp, iOS'ta Core ML/Foundation Models çağrısı olacak — commonMain bu detayı hiç bilmeyecek.

**Adım 6.3 — Katmanlı (tiered) sınıflandırma pipeline'ını kur**
- **Katman 1 (her zaman çalışır, milisaniyeler sürer):** Kural tabanlı + gönderen geçmişi tabanlı hızlı filtre. Örn. "bu paket adından daha önce 20 bildirim geldi, kullanıcı hiçbirini açmadı → yüksek olasılıkla bültensel". Bu katman hiç LLM çağırmaz, sadece commonMain'deki basit heuristikler.
- **Katman 2 (Katman 1 belirsiz kaldığında tetiklenir, ~%10-15 bildirim):** Yerel LLM'e gönder, kategori + güven skoru + kısa gerekçe al.
- **Katman 3 (opsiyonel, kullanıcı isterse veya cihaz güçlüyse):** Özet metni üretimi için daha büyük context'li model çağrısı (sadece özet oluşturma anında, gerçek zamanlı değil).
- Bu katmanlama pil tüketimini kontrol altında tutmanın tek yolu — her bildirimde tam LLM çalıştırmak gerçek cihazlarda kabul edilemez pil tüketimine yol açar.

**Adım 6.4 — Model performans testi ve doğruluk ölçümü**
- Gerçekçi bir "sentetik bildirim seti" oluştur (banka, e-ticaret, sosyal medya, mesajlaşma örnekleri) ve modelin doğruluğunu, yanlış pozitif/negatif oranını ölçen bir test harness yaz (`:shared:classification` içinde test modülü).
- Bunu tek seferlik yapma — CI'da her model güncellemesinde otomatik regresyon testi olarak çalıştır.

**Adım 6.5 — Model güncelleme mekanizması**
- Model dosyasını uygulama içine gömmek yerine, ilk açılışta indirilecek ayrı bir asset olarak tasarla (uygulama boyutunu şişirmemek ve modeli store güncellemesi beklemeden iyileştirebilmek için).

---

## 7. Faz 4 — Kişiselleştirme / Öğrenme Katmanı (2-3 hafta)

**Adım 7.1 — Geri bildirim toplama UI'ı**
- Her bildirim kartında basit 👍/👎 veya "yanlış kategori, düzelt" aksiyonu.
- Bu geri bildirimi `GeriBildirimRepository` üzerinden yerel veritabanına yaz.

**Adım 7.2 — Cihaz üzerinde hafif öğrenme mekanizması**
- Tam bir LLM fine-tuning yerine, Katman 1'in heuristik ağırlıklarını güncelleyen basit bir online-learning yaklaşımı kur (örn. gönderen bazlı güven skorunu her geri bildirimde küçük adımlarla güncelleyen bir Bayesian/ağırlıklı ortalama sistemi). Bu, tam LLM eğitimi kadar karmaşık olmadan gerçek kişiselleşme sağlar.
- Daha ileri seviye (v2 hedefi): LoRA benzeri hafif adaptör katmanlarının cihaz üzerinde güncellenmesi — bu, mevcut mobil donanımda hâlâ deneysel, bu yüzden MVP'de zorunlu tutma.

**Adım 7.3 — Kişiselleşme etkisini kullanıcıya göster**
- "Son 2 haftada senin düzeltmelerinle doğruluk %78'den %91'e çıktı" gibi somut geri bildirim — bu hem güven inşa eder hem de kullanıcıyı geri bildirim vermeye teşvik eder.

---

## 8. Faz 5 — Kural Motoru: VIP ve Acil Durum Güvenlik Ağı (1-2 hafta)

**Adım 8.1 — VIP kişi/uygulama listesi yönetimi**
- Kullanıcının rehberinden veya manuel olarak 3-5 "her koşulda geç" kişisi/uygulaması seçebileceği bir ayar ekranı.
- Bu liste, Katman 1'den önce kontrol edilir — VIP eşleşirse hiçbir sınıflandırma beklenmeden anında bildirim geçer.

**Adım 8.2 — Acil durum dil kalıbı tespiti**
- Basit ama güvenilir bir anahtar kelime + kalıp listesi (dilin farklı ifade biçimlerini kapsayacak şekilde) oluştur; bu liste LLM'e gitmeden önce çalışan bir ön-filtre olmalı çünkü gecikme burada kritik.
- Bu katmanın **yanlış negatif oranını sıfıra yakın tutmak** önceliklidir — yanlış pozitif (gereksiz yere acil işaretlemek) kabul edilebilir, ama gerçek bir acil durumu kaçırmak kabul edilemez. Bu tasarım ilkesini kodun her yerinde koru.

**Adım 8.3 — Bağlamsal erteleme motoru**
- `BaglamDurumu` (odaklanmış / sürüş / toplantıda / serbest) hesaplamasını Android'de sensör verisi (ivmeölçer, ekran kullanım durumu, hangi uygulamanın ön planda olduğu) ve takvim entegrasyonu ile besle.
- **Kritik kural:** Bağlamsal erteleme, VIP ve acil durum katmanlarından SONRA çalışır, önce değil. Yani "şu an odaklanmışsın" kararı, zaten VIP/acil olarak işaretlenmiş bir bildirimi asla erteleyemez.

---

## 9. Faz 6 — Özet Bildirimleri (Sabah/Akşam Bülteni) (1-2 hafta)

**Adım 9.1 — Gruplama algoritması**
- Bültensel kategorideki bildirimleri kaynak uygulamaya ve konuya göre grupla (`:shared:digest`).

**Adım 9.2 — Özet metni üretimi**
- Katman 3 LLM çağrısıyla kısa, okunabilir bir özet metni oluştur. Şablon + LLM hibrit yaklaşımı öner: sayısal kısım (kaç bildirim, hangi kategoriden) şablonla, anlatı kısmı LLM ile üretilsin — bu, LLM'in "halüsinasyon" riskini azaltır.

**Adım 9.3 — Zamanlama**
- Kullanıcının belirlediği saatlerde tetiklenen yerel bildirim (Android'de WorkManager periodic work, iOS'ta BGTaskScheduler — iOS'un arka plan görev garantisi daha kısıtlı olduğu için burada "kesin saat" yerine "yaklaşık pencere" beklentisi kur).

**Adım 9.4 — Aksiyon butonları**
- Özet içindeki her öğeye deep link ekle (ör. bankacılık uygulamasını doğrudan ödeme ekranına yönlendiren intent/URL scheme).

---

## 10. Faz 7 — iOS Özel Yol: Orkestrasyon Katmanı (2-3 hafta)

**Adım 10.1 — Notification Service Extension kurulumu**
- Bu extension yalnızca *senin uygulamana gelen* push bildirimlerini zenginleştirebilir, sistem çapında diğer uygulamaların bildirimlerini okuyamaz. Bunu MVP kapsamının dışında, "gelecekte kendi push kanalın olursa" notu olarak işaretle.

**Adım 10.2 — Focus Filters ve Shortcuts entegrasyonu**
- Kullanıcının kendi Focus modlarını (Apple'ın native "Rahatsız Etme" sistemi) senin uygulamandan tetikleyebileceği bir Shortcuts entegrasyonu kur.
- Örn: "Derin Çalışma" Focus'u aktive olduğunda, senin uygulaman kullanıcıya "hangi VIP kişiler geçsin" sorusunu önceden sorup Focus ayarlarını buna göre yapılandırır.

**Adım 10.3 — Şeffaf beklenti yönetimi**
- iOS sürümünün pazarlama metninde "bildirim içeriğini okur" gibi bir iddiada bulunma — bu hem yanlış hem App Store'da reddedilme riski taşır. Bunun yerine "Apple'ın öncelik sistemini senin için optimize eder" mesajı kullan.

---

## 11. Faz 8 — UI/UX Katmanı (Compose Multiplatform) (2-3 hafta, diğer fazlarla paralel yürüyebilir)

**Adım 11.1 — Ana ekranlar**
- Bildirim havuzu (bekleyenler), Fırsat Radarı, Günlük Özet kartı, Ayarlar (VIP liste, kategori hassasiyeti, özet saatleri).

**Adım 11.2 — Onboarding akışı**
- Bildirim erişim izni açıklaması → VIP kişi seçimi → ilk hassasiyet kalibrasyonu (kullanıcıya 5-6 örnek bildirim gösterip "bu sana göre acil mi?" diye sorarak soğuk başlangıç problemini kısmen çöz).

**Adım 11.3 — Güven ve şeffaflık UI'ı**
- Her sınıflandırma sonucunun yanında "neden bu kategori" gerekçe metni göster (Bölüm 6.3'teki gerekçe alanını burada kullanıcıya sun).

**Adım 11.4 — Platformlar arası tasarım tutarlılığı**
- Compose Multiplatform ile paylaşılan bileşen kütüphanesi kur, ama iOS'ta native hissettiren detaylara (haptic feedback, swipe jestleri) özen göster — Android bileşenlerini iOS'a birebir taşımak "yabancı uygulama" hissi yaratır.

---

## 12. Test Stratejisi (Tüm fazlar boyunca sürekli)

1. **Birim testleri:** `:shared` modüllerinin tamamı — kural motoru, katman geçiş mantığı, gruplama algoritması. KMP'nin `commonTest` source set'i ile hem Android hem iOS'ta aynı testleri çalıştır.
2. **Model doğruluk testleri:** Sentetik + (izin alınmış, anonimleştirilmiş) gerçek bildirim örnekleriyle otomatik regresyon seti (Bölüm 6.4).
3. **Entegrasyon testleri:** Android'de gerçek `NotificationListenerService` davranışını Robolectric veya enstrümantasyon testleriyle doğrula.
4. **Pil/performans testleri:** Android Studio Profiler ve Xcode Instruments ile gerçek cihazda 24 saatlik pil tüketim testi — bunu her büyük sürüm öncesi zorunlu kıl.
5. **Kullanıcı testi (beta):** Kapalı beta grubuyla 2-3 haftalık gerçek kullanım — özellikle yanlış pozitif/negatif oranını ve "acil durum kaçırma" vakalarını izle (bu, ürünün güven temelini oluşturduğu için en kritik test).

---

## 13. Gizlilik, Güvenlik ve Mağaza Uyumluluğu

**Adım 13.1 — Veri akışı dokümantasyonu**
- Hangi verinin cihazdan hiç çıkmadığını (bildirim içeriği, ham metin) ve hangisinin (yalnızca kullanıcı açıkça izin verirse) senkronize olabileceğini (VIP liste, ayarlar — asla içerik) net bir tabloda tut.

**Adım 13.2 — Google Play "Bildirim Dinleyici Erişimi" politikası**
- Google, bu iznin kullanıldığı uygulamalar için ek inceleme yapar ve iznin "temel işlevsellik" için gerekli olduğunu açıkça göstermeni ister. Store listing ve in-app açıklamada bunu şeffaf anlat; kabul öncesi ek gecikmeyi zaman planına ekle.

**Adım 13.3 — Apple App Store inceleme riski**
- iOS sürümünde "bildirim okuma" iddiası olmadığından emin ol (Bölüm 10.3). Foundation Models/Core ML kullanımını ve cihaz gereksinimlerini (Apple Intelligence yalnızca belirli çip/cihazlarda çalışır) store açıklamasında netleştir.

**Adım 13.4 — KVKK/GDPR uyumluluğu**
- Yerelde işlenen ve dışarı hiç çıkmayan veri için dahi, kullanıcıya açık bir gizlilik politikası ve veri silme (uygulama içi "tüm geçmişi sil") özelliği sağla.

---

## 14. Aşamalı Yol Haritası (Özet Zaman Çizelgesi)

| Faz | İçerik | Tahmini Süre |
|---|---|---|
| 0 | Kurulum, CI/CD, gizlilik dokümantasyonu | 1-2 hafta |
| 1 | Domain katmanı, veri modeli, SQLDelight | 1-2 hafta |
| 2 | Android bildirim erişim katmanı | 2-3 hafta |
| 3 | Yerel LLM entegrasyonu (en riskli faz) | 3-4 hafta |
| 4 | Kişiselleştirme / öğrenme katmanı | 2-3 hafta |
| 5 | VIP + acil durum kural motoru | 1-2 hafta |
| 6 | Özet bildirimleri | 1-2 hafta |
| 7 | iOS orkestrasyon katmanı | 2-3 hafta |
| 8 | UI/UX (paralel yürüyebilir) | 2-3 hafta |
| — | Kapalı beta + iyileştirme | 3-4 hafta |

**Toplam gerçekçi MVP süresi (tek geliştirici, tam zamanlı):** ~20-26 hafta. Ekip büyürse paralelleştirme ile kısalır, özellikle Faz 3 (LLM) ve Faz 2 (Android bildirim katmanı) aynı anda farklı kişiler tarafından yürütülebilir çünkü `expect/actual` sınırı sayesinde birbirini bloklamazlar.

**Önerilen MVP kapsamı (ilk store sürümü için neyi ÇIKARMALISIN):**
- Sadece Android ile başla. iOS'u v2'ye ertele — orkestrasyon katmanı ayrı bir geliştirme çabası ve farklı bir değer önermesi gerektiriyor, aynı sürümde ikisini birden yetiştirmeye çalışmak riskleri katlar.
- Katman 3 (özet üretimi için büyük model) yerine v1'de şablon tabanlı özet kullan, LLM özet üretimini v1.1'e bırak.
- Cihaz üzerinde öğrenme (Faz 7) için basit ağırlık güncellemesiyle başla, LoRA/adaptör tabanlı ileri seviye kişiselleşmeyi v2 hedefi yap.

---

## 15. Riskler ve Azaltma Stratejileri

| Risk | Etki | Azaltma |
|---|---|---|
| Yerel LLM'in pil tüketimi kullanıcıyı caydırır | Yüksek | Katmanlı mimari (Bölüm 6.3), sürekli profiling |
| Yanlış negatif (gerçek acil durumu kaçırma) | Kritik/güven kaybı | VIP + acil durum ön-filtresi, sıfır toleranslı test seti |
| Android'in arka plan servis kısıtlamaları servisi öldürür | Orta-Yüksek | Foreground service + kullanıcıya pil optimizasyonu istisnası anlatımı |
| Google Play bildirim erişim izni incelemesinde gecikme | Orta | Erken başvuru, şeffaf açıklama, Faz 0'da hazırlık |
| iOS'ta gerçekçi olmayan beklenti (bildirim okuma) | Yüksek/reddedilme riski | Baştan farklı konumlandırma (Bölüm 10) |
| KMP'de iOS LLM runtime olgunluğu yetersiz kalırsa | Orta | Faz 3'te en az iki alternatif runtime'ı paralel değerlendir, tek seçeneğe erken kilitlenme |

---

## 16. Başarı Metrikleri (MVP Sonrası İzlenecekler)

- Sınıflandırma doğruluğu (kullanıcı geri bildirimine göre, haftalık trend).
- Acil durum yanlış negatif oranı (hedef: sıfıra yakın).
- Günlük aktif kullanım süresi + "odak kesintisi" sayısındaki azalma (kullanıcının kendi raporladığı önce/sonra).
- Geri bildirim verme oranı (kişiselleşme döngüsünün çalışıp çalışmadığının göstergesi).
- Pil tüketim yüzdesi (24 saatlik ortalama, cihaz kategorisine göre segmentli).

---

Bu plan, sırayla uygulandığında hem teknik riskleri (özellikle LLM entegrasyonu ve iOS kısıtları) en başta yüzeye çıkarıyor hem de MVP'yi gerçekçi bir kapsamda tutuyor. Faz 3 ve Faz 7'yi atlamadan, ama bilinçli olarak MVP dışına iterek ilerlemen, "her şeyi aynı anda mükemmel yapmaya çalışıp hiçbirini bitirememe" riskinden seni korur.
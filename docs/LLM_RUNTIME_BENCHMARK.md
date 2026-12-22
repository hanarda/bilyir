# Nöbetçi — Yerel LLM Runtime & Model Kararı (NBT-013)

**Durum:** İnsan tarafından araştırılmış ve onaylanmıştır.  

---

## 1. Karar (Tek ve Net Seçenek)

- **Runtime Motoru:** **LiteRT-LM** (Google AI Edge)
- **Model:** **Gemma 3 270M**, görev-özel fine-tuning ile (bildirim sınıflandırma + kısa özet üretimi)
- **Nicelleştirme (Quantization):** INT4 (QAT - Quantization Aware Training checkpoint'leri mevcut)

---

## 2. Taslak Değerlendirmesi ve Düzeltmeler

| Alan | Detay & Düzeltme |
|---|---|
| **Runtime Motoru** | MediaPipe LLM Inference API artık bakım modundadır ve kullanımdan kaldırılmaktadır. Google resmi olarak LiteRT-LM'e geçişi yönlendirmektedir. |
| **Model Seçimi** | Qwen2.5-0.5B-Instruct yerine, küçük metin sınıflandırma ve talimat takip (IFEval) görevlerinde daha yüksek performans gösteren **Gemma 3 270M** seçilmiştir. |
| **Lisans Politikası** | Gemma Kullanım Şartları ticari gömme ve dağıtıma izin verir. Google'ın Yasak Kullanım Politikası'nın uygulama içi lisans/mağaza açıklamasına eklenmesi gerekmektedir. |
| **Kategori & Terminoloji** | Prompt şablonundaki kategoriler `domain:Kategori` enum'u (`Acil`, `Firsat`, `Bultensel`, `Sosyal`, `Sistem`) ile birebir eşleştirilmiştir. |

---

## 3. Neden LiteRT-LM?

- Üretime hazır, aktif geliştirilen Google AI Edge mimarisidir. Android, iOS, Web ve Desktop platformlarını kapsar.
- iOS tarafında yerel Swift API ve Metal GPU hızlandırma desteği bulunur.
- Gemma, Llama, Phi-4 ve Qwen gibi geniş model desteği sayesinde gelecekte runtime değiştirmeden model güncellenebilir.
- **Sınırlama:** iOS üzerinde Apple Neural Engine (NPU) hızlandırması şu an LiteRT üzerinden doğrudan desteklenmemektedir; çıkarım CPU/GPU üzerinden çalışır. Bu performans farkı Faz 7'de gerçek cihazda ölçülecektir.

---

## 4. Neden Gemma 3 270M?

- Metin sınıflandırma, varlık çıkarımı ve niyet yönlendirme gibi dar kapsamlı görevlerde fine-tuning için özel olarak geliştirilmiştir.
- IFEval (talimat takip) testlerinde SmolLM2-135M ve Qwen2.5-0.5B alternatiflerinden belirgin şekilde üstündür.
- Pixel 9 Pro ölçümlerine göre 25 konuşma boyunca %0,75'in altında pil tüketir.
- INT4 nicelleştirme ile bellek kullanımı **~125 MB RAM** seviyesine iner (500 MB hedefimizin çok altında).

---

## 5. Doğrulanması Gereken Açık Noktalar (Açık Boşluklar)

- **Türkçe Sayısal Doğruluk:** Gemma 3 270M çok dilli (multilingual) bir modeldir ancak Türkçe için özel bir sayısal benchmark yayınlanmamıştır. NBT-017 bileti kapsamında sentetik test seti oluşturularak gerçek doğruluk ölçülecektir.
- **Uçtan Uca Gecikme (Pipeline Latency):** Katman 1 -> Katman 2 -> Katman 3 geçişleri dahil toplam gecikme süresi NBT-017 ve Faz 7 canlı cihaz testlerinde doğrulanacaktır.

---

## 6. Kategori ve Katman Mimarisi

* **Kategoriler (Domain Enum):** `Acil`, `Firsat`, `Bultensel`, `Sosyal`, `Sistem`.
* **Katman Tanımı:**
  - **Katman 1 / 2:** Heuristik ve kural motoru (LLM kullanılmaz, <5 ms).
  - **Katman 3:** Gemma 3 270M / LiteRT-LM (Belirsiz bildirimler için yerel LLM).
* **VIP & Acil Filtresi:** Ayrı bir ön kontrol ("Gate") olarak işler; acil bildirimler Katman 3 LLM'e girmeden anında iletilir.

---

## 7. Güncellenmiş Prompt Şablonu

```text
System: Sen Nöbetçi uygulamasının cihaz içi bildirim analizörüsün. Bildirimi analiz et ve YALNIZCA aşağıdaki JSON formatında yanıt ver.

Kategori Enum Değerleri:
- Acil
- Firsat
- Bultensel
- Sosyal
- Sistem

JSON Formatı:
{
  "kategori": "Acil" | "Firsat" | "Bultensel" | "Sosyal" | "Sistem",
  "guvenSkoru": 0.0 - 1.0 arası float,
  "gerekce": "Tek cümle açıklama",
  "ozet": "Tek cümle özet"
}

Bildirim Başlığı: {BASLIK}
Bildirim Gövdesi: {GOVDE}
```

---

## Kaynaklar
- [Google AI Edge LiteRT-LM Overview](https://developers.google.com/edge/litert-lm/overview)
- [MediaPipe GenAI Deprecation Note](https://ai.google.dev/edge/mediapipe/solutions/genai/llm_inference)
- [Google Gemma 3 270M Announcement](https://developers.googleblog.com/en/introducing-gemma-3-270m/)

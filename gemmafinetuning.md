# Nöbetçi — Gemma 3 270M LoRA Fine-Tuning & Few-Shot Planı
### Cihaz-İçi Bildirim Sınıflandırıcı için Özelleştirme (v1 / v1.1 hedefi)

**Amaç:**  
Gemma 3 270M (instruction-tuned) modelini, Nöbetçi’nin katmanlı sınıflandırma pipeline’ı (özellikle Katman 2) için bildirim kategorilerine (Acil, Fırsat, Bültensel, Sosyal, Sistem) özel hale getirmek.  
Çıktı: yüksek doğruluk + çok düşük yanlış negatif (özellikle Acil), Türkçe destekli, <300 MB INT4/Q4 model dosyası, mevcut `LlmEngine` expect/actual arayüzüne uyumlu.

**Temel prensipler (asla ihlal etme):**
- Ham bildirim metni asla sunucuya çıkmaz. Fine-tuning veri seti tamamen anonim / sentetik / kullanıcıdan açık rıza ile toplanmış ve hash’lenmiş / PII scrubbed olmalıdır.
- Model boyutu hedefi: INT4 / Q4_K_M → ~240-280 MB.
- Inference hedefi: bildirim başına <200-250 ms (orta seviye Android cihazda).
- VIP + Acil ön-filtreleri (Katman 0/1) fine-tuned modelden **önce** çalışmaya devam eder.
- Few-shot, full LoRA’ya alternatif veya hibrit olarak kullanılabilir (özellikle kişisel kullanıcı verisi için).

**Referans kaynaklar (güncel tut):**
- Google resmi: “Own your AI: Learn how to fine-tune Gemma 3 270M and run it on-device” (Colab + MediaPipe / LiteRT)
- Model: `google/gemma-3-270m-it` (veya Unsloth varyantı)
- FunctionGemma (270M tabanlı) örnek olarak incelenebilir.
- Unsloth, PEFT + TRL, MediaPipe LLM Inference / LiteRT-LM, llama.cpp GGUF.

---

## 0. Ön Hazırlık & Araştırma (Agent önce bunu yap)

🔍 **ÖNCE ARAŞTIR** (kod yazmadan):

1. Hugging Face’te güncel model ID’leri:
   - `google/gemma-3-270m-it`
   - `google/gemma-3-270m` (base)
   - Unsloth / QAT varyantları
2. Resmi Colab notebook’ları:
   - Fine-tune Gemma 3 270M (emoji örneği)
   - Convert to LiteRT / MediaPipe
   - Convert to ONNX (Transformers.js)
3. Mevcut Nöbetçi runtime’ları (MediaPipe LLM Inference, llama.cpp, Core ML / MLX) hangisinin LoRA adapter veya merged model desteklediğini doğrula.
4. Türkçe morfoloji / bildirim dili için tokenizer davranışı (256k vocab avantajı).

**Kabul kriteri:** Kısa bir “Research Summary” markdown’ı yaz (model ID, önerilen quantization, deployment path’leri).

---

## 1. Veri Seti Tasarımı (En Kritik Adım)

### 1.1 Veri Kaynakları (öncelik sırası)
1. **Sentetik veri (zorunlu başlangıç):** LLM (Gemini / Claude / GPT) ile üretilmiş, gerçekçi Türkçe + İngilizce bildirim örnekleri.
2. **Anonimleştirilmiş kullanıcı geri bildirimi:** Mevcut `geri_bildirim_kayitlari` tablosundan (sadece kategori + hash + paket adı + kullanıcı düzeltmesi). Ham metin asla.
3. **Kamu / açık veri setleri:** Bildirim benzeri kısa metinler (varsa), banka / e-ticaret / sosyal medya bildirim şablonları.
4. **Few-shot seed set:** Her kategori için 8-15 yüksek kaliteli örnek (prompt içinde kullanılacak).

### 1.2 Veri Formatı (Instruction Tuning)
Her örnek şu şablonda olmalı (Gemma chat template’ine uyumlu):

```json
{
  "messages": [
    {
      "role": "system",
      "content": "Sen Nöbetçi bildirim sınıflandırıcısısın. Verilen bildirim metnini ve bağlamı analiz ederek yalnızca şu kategorilerden birini döndür: Acil, Firsat, Bultensel, Sosyal, Sistem. Ayrıca kısa bir gerekçe (max 1 cümle) ve 0.0-1.0 güven skoru ver. JSON formatında cevapla."
    },
    {
      "role": "user",
      "content": "Paket: com.banka.app\nBaşlık: Ödeme hatırlatması\nMetin: Kartınızdan 1.250 TL çekim denemesi başarısız oldu. Hemen kontrol edin.\nBağlam: Serbest"
    },
    {
      "role": "assistant",
      "content": "{\"kategori\": \"Acil\", \"guven\": 0.92, \"gerekce\": \"Finansal işlem başarısızlığı ve acil eylem çağrısı içeriyor.\"}"
    }
  ]
}
```

**Zorunlu alanlar:**
- kategori (enum)
- guven (float)
- gerekce (kısa Türkçe)

**Denge:**
- Acil sınıfı için oversampling + hard negative örnekler (yanlışlıkla Acil sanılabilecek Bültensel / Sosyal).
- Her kategoriden minimum 300-500 örnek (toplam 2k-5k başlangıç için yeterli).
- Türkçe ağırlıklı (%70+), İngilizce karışık.

### 1.3 Gizlilik & Temizlik Pipeline
- PII scrubber (isim, telefon, IBAN, e-posta regex + NER).
- Hash kontrolü: aynı bildirim hash’i birden fazla kez eklenmesin.
- Train / Val / Test split: 80 / 10 / 10, stratified.
- Test setinde özellikle “Acil kaçırma” senaryoları bol olsun.

**Ticket önerisi:** `NBT-LORA-001: Sentetik + anonim veri seti oluşturma ve formatlama`

---

## 2. Fine-Tuning Ortamı

### 2.1 Önerilen Stack (2026 itibarıyla)
- **Hızlı başlangıç:** Google Colab (ücretsiz T4) + Unsloth veya resmi PEFT + TRL
- Alternatif: Yerel RTX 3060/4060+ veya A100
- Kütüphaneler:
  ```bash
  pip install unsloth transformers peft trl bitsandbytes datasets accelerate
  # veya resmi:
  pip install transformers peft trl bitsandbytes datasets
  ```

### 2.2 Model Yükleme (QLoRA)
```python
from unsloth import FastLanguageModel  # tercih edilen
# veya
from transformers import AutoModelForCausalLM, BitsAndBytesConfig
from peft import LoraConfig, get_peft_model, prepare_model_for_kbit_training

model_id = "google/gemma-3-270m-it"

bnb_config = BitsAndBytesConfig(
    load_in_4bit=True,
    bnb_4bit_quant_type="nf4",
    bnb_4bit_compute_dtype=torch.bfloat16,
    bnb_4bit_use_double_quant=True,
)

model = AutoModelForCausalLM.from_pretrained(
    model_id,
    quantization_config=bnb_config,
    device_map="auto",
    attn_implementation="eager",  # gerekirse
)
tokenizer = AutoTokenizer.from_pretrained(model_id)
if tokenizer.pad_token is None:
    tokenizer.pad_token = tokenizer.eos_token
```

### 2.3 LoRA Konfigürasyonu (önerilen başlangıç)
```python
lora_config = LoraConfig(
    r=16,                    # 8-32 arası dene; 16 iyi denge
    lora_alpha=32,
    lora_dropout=0.05,
    bias="none",
    task_type="CAUSAL_LM",
    target_modules=[
        "q_proj", "k_proj", "v_proj", "o_proj",
        "gate_proj", "up_proj", "down_proj"
    ],
)
```

**Not:** Gemma 3 270M’de embedding katmanı büyük (~170M). Gerekirse embedding’lere de LoRA ekleme deneyebilirsin (ama bellek artar).

### 2.4 Eğitim Hiperparametreleri (başlangıç)
| Parametre                  | Değer          | Not |
|---------------------------|----------------|-----|
| max_seq_length            | 512            | Bildirimler kısa |
| per_device_train_batch_size | 4-8          | T4’e göre ayarla |
| gradient_accumulation_steps | 4            | Effective batch ~16-32 |
| learning_rate             | 2e-4           | |
| num_train_epochs          | 2-4            | Overfit’e dikkat |
| warmup_ratio              | 0.05-0.1       | |
| lr_scheduler_type         | cosine         | |
| optim                     | adamw_8bit / paged_adamw_8bit | |
| max_steps                 | -              | veya epoch bazlı |

**SFTTrainer** (TRL) kullan. Formatting fonksiyonunda Gemma chat template’ini uygula.

**Ticket:** `NBT-LORA-002: QLoRA eğitim scripti + Colab notebook`

---

## 3. Değerlendirme & Regresyon

### 3.1 Metrikler (zorunlu)
- Overall accuracy / weighted F1
- **Per-class F1**, özellikle **Acil recall** (yanlış negatif = kritik)
- Confusion matrix
- Güven skoru kalibrasyonu (yüksek güvenli yanlışlar)
- Inference latency (CPU / NPU / GPU)

### 3.2 Test Harness
Mevcut `shared/classification` test setine entegre et:
- Sentetik test seti + gerçek geri bildirim örnekleri
- “Hard negatives” seti (Acil gibi görünen ama Bültensel olanlar)
- CI’da her model güncellemesinde otomatik çalışsın

**Kabul kriteri:** Acil sınıfında recall ≥ 0.97, overall F1 ≥ 0.85 (hedef değerler; veriye göre ayarla).

**Ticket:** `NBT-LORA-003: Değerlendirme harness + confusion matrix + Acil recall kapısı`

---

## 4. Model Birleştirme, Quantization & Export

### 4.1 Seçenekler
1. **Merged full model** → sonra quantize
2. **LoRA adapter ayrı tutulur** (base model + adapter) — güncelleme kolaylığı için tercih edilebilir (MediaPipe / LiteRT destekliyorsa)

### 4.2 Hedef Formatlar (platformlara göre)
| Platform       | Format                  | Runtime                  | Not |
|----------------|-------------------------|--------------------------|-----|
| Android        | LiteRT / .task / .bin   | MediaPipe LLM Inference / LiteRT-LM | Resmi Google yolu |
| Android        | GGUF Q4_K_M / Q4_0      | llama.cpp                | Alternatif |
| iOS            | Core ML / MLX           | Core ML / MLX            | |
| Genel          | GGUF                    | llama.cpp / Ollama       | Test için |

**Adımlar:**
1. LoRA’yı base modele merge et (veya adapter olarak sakla).
2. Resmi LiteRT conversion notebook’unu takip et (Gemma 3 270M için hazır).
3. INT4 / Q4 quantization uygula (QAT checkpoint varsa öncelik ver).
4. Boyut ve kalite kaybını ölç.

**Ticket:** `NBT-LORA-004: Merge + Quantize + LiteRT / GGUF export pipeline`

---

## 5. Few-Shot Stratejisi (LoRA’ya Alternatif / Hibrit)

Full fine-tuning her kullanıcı için mümkün değil. Bu yüzden:

### 5.1 Statik Few-Shot (MVP)
- System prompt + 4-8 yüksek kaliteli örnek (her kategoriden 1-2).
- Prompt boyutu: max 300-400 token.
- Katman 2’de kullan.

### 5.2 Dinamik / Kişisel Few-Shot (v1.1+)
- Kullanıcının son 10-20 geri bildirimi (sadece kategori + hash + paket) prompt’a eklenir.
- “Bu kullanıcının geçmiş düzeltmelerine göre sınıflandır” talimatı.

### 5.3 Hibrit
- Global LoRA (genel Türkçe bildirim dağılımı) + kullanıcıya özel few-shot.
- İleride: kullanıcıya özel mini LoRA adapter (çok küçük rank, sadece o kullanıcının verisiyle, cihaz üzerinde veya sunucuda anonim).

**Ticket:** `NBT-LORA-005: Few-shot prompt template + dinamik örnek seçici`

---

## 6. Nöbetçi Entegrasyonu

### 6.1 `LlmEngine` Güncellemesi
```kotlin
// shared/ai-inference
expect class LlmEngine {
    suspend fun siniflandir(
        metin: String,
        baglam: BaglamDurumu,
        fewShotOrnekler: List<FewShotOrnek>? = null
    ): SiniflandirmaSonucu
}
```

- Android actual: MediaPipe / llama.cpp ile yeni model dosyasını yükle.
- Model indirme mekanizması (NBT-018) güncellensin: yeni versiyon hash’i + boyut kontrolü.
- Fallback: model yüklenemezse veya inference başarısızsa Katman 1’e düş.

### 6.2 Model Versiyonlama
- `model_version.json`: version, hash, size, training_date, metrics (F1, Acil recall)
- Otomatik güncelleme: Wi-Fi + şarjdayken arka planda.

**Ticket:** `NBT-LORA-006: LlmEngine actual güncelleme + model indirme entegrasyonu`

---

## 7. Aşamalı Yol Haritası (Ticket Sırası)

| Ticket ID          | İçerik                                      | Öncelik | İnsan Onayı |
|--------------------|---------------------------------------------|---------|-------------|
| NBT-LORA-000       | Araştırma özeti (model ID, notebook’lar)    | P0      | 🔴         |
| NBT-LORA-001       | Veri seti oluşturma + formatlama + PII scrub| P0      | 🔴         |
| NBT-LORA-002       | QLoRA eğitim scripti / Colab                | P0      |            |
| NBT-LORA-003       | Değerlendirme harness + metrik kapıları     | P0      | 🔴 (Acil)  |
| NBT-LORA-004       | Merge + Quantize + export (LiteRT/GGUF)     | P0      |            |
| NBT-LORA-005       | Few-shot template + dinamik seçici          | P1      |            |
| NBT-LORA-006       | LlmEngine entegrasyonu + model indirme      | P0      |            |
| NBT-LORA-007       | A/B test altyapısı (eski vs yeni model)     | P1      |            |
| NBT-LORA-008       | Pil / latency gerçek cihaz profili          | P1      | 🔴         |

**Önerilen sıra:** 000 → 001 → 002 → 003 → 004 → 006 → 005 → 007 → 008

---

## 8. Riskler ve Azaltma

| Risk                              | Etki     | Azaltma |
|-----------------------------------|----------|---------|
| Acil sınıfında yanlış negatif     | Kritik   | Oversampling + hard negative + insan gözden geçirmeli test seti |
| Türkçe performans düşüklüğü       | Yüksek   | Türkçe ağırlıklı veri + morfoloji örnekleri |
| Quantization kalite kaybı         | Orta     | QAT checkpoint kullan, Q4_K_M tercih et, insan eval |
| Model boyutu / indirme süresi     | Orta     | <280 MB hedef, delta update düşün |
| Overfitting (küçük veri)          | Orta     | Erken durdurma, validation loss, data augmentation |
| Runtime uyumsuzluğu (MediaPipe vs llama.cpp) | Orta | İki export yolu paralel tut |

---

## 9. Başarı Kriterleri (MVP için)

- [ ] Acil recall ≥ %97 (test setinde)
- [ ] Overall weighted F1 ≥ %85
- [ ] INT4/Q4 model boyutu ≤ 280 MB
- [ ] Orta seviye Android cihazda ortalama inference ≤ 250 ms
- [ ] Mevcut Katman 1 + VIP + Acil ön-filtreleri bozulmadan çalışıyor
- [ ] Model güncellemesi kullanıcı verisini cihaz dışına çıkarmıyor
- [ ] Few-shot ile en az +3-5 puan F1 artışı (kişisel örneklerle)

---

## 10. Agent’a Verirken Kullanılacak Başlık Notu

> “Bu Nöbetçi KMP projesinin Gemma 3 270M özelleştirme planıdır.  
> shared modülleri platform bağımsız tut.  
> Ham bildirim metni asla sunucuya veya eğitim setine ham haliyle girmez.  
> Acil sınıfında yanlış negatif toleransı sıfıra yakındır — bu konuda insan onayı olmadan ‘geçti’ deme.  
> Kod yazmadan önce güncel google/gemma-3-270m-it, Unsloth ve resmi LiteRT conversion notebook’larını araştır.  
> Her ticket sonunda kabul kriterlerini kendi kendine doğrula ve raporda açıkça belirt.”

---

**Son Not:**  
Bu plan, projedeki mevcut “Katman 3 özet üretimi” ve “basit online-learning” hedeflerini bozmadan, sadece Katman 2 sınıflandırıcıyı güçlendirmek için tasarlanmıştır.  
İleride kullanıcıya özel mini-LoRA (cihaz üzerinde veya federated) ayrı bir faz olarak ele alınabilir.
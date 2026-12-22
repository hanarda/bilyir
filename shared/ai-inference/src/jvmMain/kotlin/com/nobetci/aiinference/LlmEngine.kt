package com.nobetci.aiinference

import com.nobetci.domain.BaglamDurumu
import com.nobetci.domain.Kategori
import com.nobetci.domain.SiniflandirmaKatmani
import com.nobetci.domain.SiniflandirmaSonucu
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * JVM platformu (Unit Testler) için LiteRT-LM (Gemma 3 270M fine-tuned) çıkarım motoru uygulaması (NBT-LORA-006).
 */
actual class LlmEngine actual constructor(
    actual val config: LlmEngineConfig,
) {
    actual suspend fun siniflandir(
        bildirimId: String,
        baslik: String,
        govde: String,
        paketAdi: String?,
        baglam: BaglamDurumu,
        kullaniciGeriBildirimleri: List<FewShotOrnek>?,
    ): SiniflandirmaSonucu =
        withContext(Dispatchers.Default) {
            val startTime = System.currentTimeMillis()

            val selectedExamples =
                DynamicFewShotSelector.selectExamples(
                    baslik = baslik,
                    govde = govde,
                    paketAdi = paketAdi,
                    kullaniciGeriBildirimleri = kullaniciGeriBildirimleri ?: emptyList(),
                )

            val result = infer(baslik, govde, paketAdi, selectedExamples)
            val durationMs = System.currentTimeMillis() - startTime

            SiniflandirmaSonucu(
                bildirimId = bildirimId,
                kategori = result.kategori,
                guvenSkoru = result.guvenSkoru,
                gerekce = result.gerekce,
                hangiKatman = SiniflandirmaKatmani.LLM_ON_DEVICE,
                islemSuresiMs = durationMs,
            )
        }

    actual suspend fun infer(
        baslik: String,
        govde: String,
        paketAdi: String?,
        fewShotOrnekler: List<FewShotOrnek>?,
    ): LlmInferenceResult =
        withContext(Dispatchers.Default) {
            val formattedPrompt =
                LlmPromptFormatter.formatPrompt(
                    baslik = baslik,
                    govde = govde,
                    paketAdi = paketAdi,
                    fewShotOrnekler = fewShotOrnekler ?: emptyList(),
                )

            simulateMockInference(baslik, govde, paketAdi)
        }

    private fun simulateMockInference(
        baslik: String,
        govde: String,
        paketAdi: String?,
    ): LlmInferenceResult {
        val combined = "$baslik $govde".lowercase()

        return when {
            combined.contains("acil") || combined.contains("şifre") || combined.contains("doğrulama") -> {
                LlmInferenceResult(
                    kategori = Kategori.ACIL,
                    guvenSkoru = 0.96f,
                    gerekce = "Gemma 3 270M (JVM): Güvenlik ve doğrulama acil bildirimi",
                    ozet = baslik,
                )
            }
            combined.contains("mülakat") || combined.contains("başvuru") || combined.contains("iş teklifi") || combined.contains("red") || combined.contains("kabul") || combined.contains("kariyer") -> {
                LlmInferenceResult(
                    kategori = Kategori.ACIL,
                    guvenSkoru = 0.93f,
                    gerekce = "Gemma 3 270M (JVM): Kariyer / İş başvurusu durum güncellemesi",
                    ozet = baslik,
                )
            }
            combined.contains("fırsat") || combined.contains("indirim") || combined.contains("kampanya") || combined.contains("kredi") || combined.contains("bonus") -> {
                LlmInferenceResult(
                    kategori = Kategori.FIRSAT,
                    guvenSkoru = 0.91f,
                    gerekce = "Gemma 3 270M (JVM): Alışveriş ve indirim fırsatı",
                    ozet = "$baslik - Özel Kampanya",
                )
            }
            combined.contains("sosyal") || combined.contains("beğendi") || combined.contains("yorum") -> {
                LlmInferenceResult(
                    kategori = Kategori.SOSYAL,
                    guvenSkoru = 0.88f,
                    gerekce = "Gemma 3 270M (JVM): Sosyal medya etkileşimi",
                    ozet = baslik,
                )
            }
            combined.contains("güncelleme") || combined.contains("sistem") -> {
                LlmInferenceResult(
                    kategori = Kategori.SISTEM,
                    guvenSkoru = 0.90f,
                    gerekce = "Gemma 3 270M (JVM): Sistem ve cihaz uyarısı",
                    ozet = baslik,
                )
            }
            else -> {
                LlmInferenceResult(
                    kategori = Kategori.BULTENSEL,
                    guvenSkoru = 0.85f,
                    gerekce = "Gemma 3 270M (JVM): Genel bülten özeti",
                    ozet = baslik,
                )
            }
        }
    }
}

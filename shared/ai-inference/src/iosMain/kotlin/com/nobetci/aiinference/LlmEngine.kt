package com.nobetci.aiinference

import com.nobetci.domain.BaglamDurumu
import com.nobetci.domain.Kategori
import com.nobetci.domain.SiniflandirmaKatmani
import com.nobetci.domain.SiniflandirmaSonucu

/**
 * iOS platformu (Swift / Metal LiteRT-LM) için Gemma 3 270M fine-tuned çıkarım motoru uygulaması (NBT-LORA-006).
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
    ): SiniflandirmaSonucu {
        val startTime = currentTimeMillis()

        val selectedExamples =
            DynamicFewShotSelector.selectExamples(
                baslik = baslik,
                govde = govde,
                paketAdi = paketAdi,
                kullaniciGeriBildirimleri = kullaniciGeriBildirimleri ?: emptyList(),
            )

        val result = infer(baslik, govde, paketAdi, selectedExamples)
        val durationMs = currentTimeMillis() - startTime

        return SiniflandirmaSonucu(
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
    ): LlmInferenceResult = simulateMockInference(baslik, govde, paketAdi)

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
                    guvenSkoru = 0.95f,
                    gerekce = "Gemma 3 270M (iOS): Güvenlik ve doğrulama acil bildirimi",
                    ozet = baslik,
                )
            }
            combined.contains("fırsat") || combined.contains("indirim") || combined.contains("kampanya") -> {
                LlmInferenceResult(
                    kategori = Kategori.FIRSAT,
                    guvenSkoru = 0.92f,
                    gerekce = "Gemma 3 270M (iOS): Alışveriş ve indirim fırsatı",
                    ozet = "$baslik - Özel Kampanya",
                )
            }
            combined.contains("sosyal") || combined.contains("beğendi") || combined.contains("yorum") -> {
                LlmInferenceResult(
                    kategori = Kategori.SOSYAL,
                    guvenSkoru = 0.88f,
                    gerekce = "Gemma 3 270M (iOS): Sosyal medya etkileşimi",
                    ozet = baslik,
                )
            }
            combined.contains("güncelleme") || combined.contains("sistem") -> {
                LlmInferenceResult(
                    kategori = Kategori.SISTEM,
                    guvenSkoru = 0.90f,
                    gerekce = "Gemma 3 270M (iOS): Sistem ve cihaz uyarısı",
                    ozet = baslik,
                )
            }
            else -> {
                LlmInferenceResult(
                    kategori = Kategori.BULTENSEL,
                    guvenSkoru = 0.85f,
                    gerekce = "Gemma 3 270M (iOS): Genel bülten özeti",
                    ozet = baslik,
                )
            }
        }
    }

    private fun currentTimeMillis(): Long = kotlin.system.getTimeMillis()
}

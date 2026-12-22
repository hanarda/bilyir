package com.nobetci.aiinference

import com.nobetci.domain.BaglamDurumu
import com.nobetci.domain.SiniflandirmaSonucu

/**
 * KMP platform-özel LiteRT-LM / Gemma 3 270M fine-tuned cihaz-içi çıkarım motoru soyutlaması (NBT-LORA-006).
 */
expect class LlmEngine(
    config: LlmEngineConfig = LlmEngineConfig(),
) {
    val config: LlmEngineConfig

    suspend fun siniflandir(
        bildirimId: String,
        baslik: String,
        govde: String,
        paketAdi: String? = null,
        baglam: BaglamDurumu = BaglamDurumu.SERBEST,
        kullaniciGeriBildirimleri: List<FewShotOrnek>? = null,
    ): SiniflandirmaSonucu

    suspend fun infer(
        baslik: String,
        govde: String,
        paketAdi: String? = null,
        fewShotOrnekler: List<FewShotOrnek>? = null,
    ): LlmInferenceResult
}

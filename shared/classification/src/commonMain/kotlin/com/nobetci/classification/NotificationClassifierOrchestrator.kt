package com.nobetci.classification

import com.nobetci.aiinference.LlmEngine
import com.nobetci.aiinference.ModelManager
import com.nobetci.aiinference.ModelManagerProvider
import com.nobetci.domain.BaglamDurumu
import com.nobetci.domain.SiniflandirmaSonucu

/**
 * Katman 1 (Heuristic) ve Katman 2 (Yerel LLM / Gemma 3 270M) orkestratörü.
 * Katman 1 güven skoru %70 altındaysa ve ModelManager modeli hazırlamışsa Katman 2 LLM çıkarımına devreder.
 * Model henüz indirilmemişse veya indirme başarısız olmuşsa Katman 1 kararına güvenli geri düşüş (fallback) yapar.
 */
class NotificationClassifierOrchestrator(
    private val heuristicClassifier: HeuristicClassifier = HeuristicClassifier(),
    private val llmEngine: LlmEngine = LlmEngine(),
    private val modelManager: ModelManager = ModelManagerProvider.instance,
    private val confidenceThreshold: Float = CONFIDENCE_THRESHOLD,
) {
    private var totalClassifications = 0
    private var layer2FallbackCount = 0
    private var modelNotReadyFallbackCount = 0

    suspend fun siniflandir(
        bildirimId: String,
        paketAdi: String,
        baslik: String,
        govde: String,
        baglam: BaglamDurumu = BaglamDurumu.SERBEST,
    ): SiniflandirmaSonucu {
        totalClassifications++

        // 1. Katman 1: Milisaniyelik Hızlı Heuristik Filtre
        val heuristicResult =
            heuristicClassifier.siniflandir(
                bildirimId = bildirimId,
                paketAdi = paketAdi,
                baslik = baslik,
                govde = govde,
                baglam = baglam,
            )

        // 2. Güven skoru eşiğin üzerindeyse Katman 1 sonucunu döndür (Hızlı Yol)
        if (heuristicResult.guvenSkoru >= confidenceThreshold) {
            return heuristicResult
        }

        // 3. Model henüz indirilmemiş veya indirilememişse Katman 1'e güvenli geri düşüş yap
        if (!modelManager.isModelReady()) {
            modelNotReadyFallbackCount++
            val suffix = "(Model henüz hazır değil, Katman 1 fallback)"
            val fallbackReason = "${heuristicResult.gerekce} $suffix"
            return heuristicResult.copy(gerekce = fallbackReason)
        }

        // 4. Güven skoru düşük ve model hazırsa Katman 2: Cihaz içi LLM Çıkarımına Devret
        layer2FallbackCount++
        return llmEngine.siniflandir(
            bildirimId = bildirimId,
            baslik = baslik,
            govde = govde,
            baglam = baglam,
        )
    }

    fun getTotalClassifications(): Int = totalClassifications

    fun getLayer2FallbackCount(): Int = layer2FallbackCount

    fun getModelNotReadyFallbackCount(): Int = modelNotReadyFallbackCount

    fun getLayer2FallbackRatio(): Float {
        if (totalClassifications == 0) return 0.0f
        return layer2FallbackCount.toFloat() / totalClassifications
    }

    companion object {
        const val CONFIDENCE_THRESHOLD = 0.70f
    }
}

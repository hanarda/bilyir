package com.nobetci.classification

import com.nobetci.domain.Kategori
import com.nobetci.domain.KullaniciGeriBildirimi

/**
 * NBT-020: Gönderen bazlı güven skorunu ve varsayılan kategori tahminini
 * kullanıcı geri bildirimleriyle dinamik olarak güncelleyen hafif online learning sınıfı.
 *
 * Aynı gönderenden art arda belirtilen eşik kadar (varsayılan: 5) "düzeltme" alındığında,
 * o gönderici için varsayılan kategori tahmini kullanıcının tercih ettiği kategoriye evrilir.
 */
class OnlineSenderFeedbackLearner(
    private val correctionThreshold: Int = CORRECTION_THRESHOLD,
) {
    // paketAdi -> (duzeltilenKategori -> ardışık düzeltme sayısı)
    private val senderCorrections = mutableMapOf<String, MutableMap<Kategori, Int>>()

    /**
     * Kullanıcı geri bildirimini kaydeder ve ilgili göndericinin öğrenme istatistiklerini günceller.
     */
    fun recordFeedback(
        paketAdi: String,
        feedback: KullaniciGeriBildirimi,
    ) {
        val categoryMap = senderCorrections.getOrPut(paketAdi) { mutableMapOf() }

        if (feedback.orijinalKategori == feedback.duzeltilenKategori) {
            // Kullanıcı otomatik sınıflandırmayı onayladıysa (👍) sayaçları sıfırla
            categoryMap.clear()
            return
        }

        // Yanlış sınıflandırma düzeltildiyse (👎) hedef kategorinin sayacını artır
        val currentCount = categoryMap.getOrElse(feedback.duzeltilenKategori) { 0 }
        categoryMap[feedback.duzeltilenKategori] = currentCount + 1
    }

    /**
     * İlgili paket adı için eşik değere ulaşmış öğrenilmiş kategori tercihi var mı kontrol eder.
     */
    fun getLearnedCategory(paketAdi: String): Kategori? {
        val categoryMap = senderCorrections[paketAdi] ?: return null
        val (bestCategory, count) = categoryMap.maxByOrNull { it.value } ?: return null
        return if (count >= correctionThreshold) bestCategory else null
    }

    fun getCorrectionCount(
        paketAdi: String,
        targetCategory: Kategori,
    ): Int = senderCorrections[paketAdi]?.get(targetCategory) ?: 0

    fun reset() {
        senderCorrections.clear()
    }

    companion object {
        const val CORRECTION_THRESHOLD = 5
    }
}

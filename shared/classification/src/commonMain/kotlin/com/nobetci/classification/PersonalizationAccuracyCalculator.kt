package com.nobetci.classification

import com.nobetci.domain.KullaniciGeriBildirimi
import kotlin.math.roundToInt

data class PersonalizationMetrics(
    val totalFeedbackCount: Int,
    val initialAccuracyPercent: Float,
    val currentAccuracyPercent: Float,
    val accuracyDeltaPercent: Float,
    val totalCorrectionsCount: Int,
    val totalApprovalsCount: Int,
    val summaryText: String,
)

/**
 * NBT-021: Gerçek veritabanındaki geri bildirim kayıtlarından (geri_bildirim_kayitlari)
 * sistemin zaman içindeki doğruluk oranını (%X'ten %Y'ye çıkış) hesaplayan sınıf.
 */
object PersonalizationAccuracyCalculator {
    const val TWO_WEEKS_MS: Long = 14L * 24 * 60 * 60 * 1000

    /**
     * Geri bildirim listesini analiz ederek kişiselleşme metriklerini ve doğruluk değişimini hesaplar.
     */
    fun calculateMetrics(
        feedbackList: List<KullaniciGeriBildirimi>,
        currentTimeMs: Long = System.currentTimeMillis(),
    ): PersonalizationMetrics {
        if (feedbackList.isEmpty()) {
            return PersonalizationMetrics(
                totalFeedbackCount = 0,
                initialAccuracyPercent = 100.0f,
                currentAccuracyPercent = 100.0f,
                accuracyDeltaPercent = 0.0f,
                totalCorrectionsCount = 0,
                totalApprovalsCount = 0,
                summaryText = "Henüz geri bildirim kaydı bulunmuyor.",
            )
        }

        val sortedList = feedbackList.sortedBy { it.zamanDamgasi }
        val twoWeeksAgoMs = currentTimeMs - TWO_WEEKS_MS

        // Son 2 haftadaki ve öncesindeki kayıtları ayrıştır
        val recentFeedback = sortedList.filter { it.zamanDamgasi >= twoWeeksAgoMs }
        val olderFeedback = sortedList.filter { it.zamanDamgasi < twoWeeksAgoMs }

        // Eğer zaman dilimi bölünmesi yapılamıyorsa (tüm veriler tek dönemdeyse), listeyi ikiye böl
        val (firstHalf, secondHalf) =
            if (olderFeedback.isNotEmpty() && recentFeedback.isNotEmpty()) {
                olderFeedback to recentFeedback
            } else {
                val midIndex = (sortedList.size / 2).coerceAtLeast(1)
                sortedList.take(midIndex) to sortedList.drop(midIndex).ifEmpty { sortedList }
            }

        val firstHalfAccuracy = calculateAccuracy(firstHalf)
        val secondHalfAccuracy = calculateAccuracy(secondHalf)
        val delta = secondHalfAccuracy - firstHalfAccuracy

        val totalCorrections = feedbackList.count { it.orijinalKategori != it.duzeltilenKategori }
        val totalApprovals = feedbackList.count { it.orijinalKategori == it.duzeltilenKategori }

        val deltaSign = if (delta >= 0) "+" else ""
        val initAcc = firstHalfAccuracy.roundToInt()
        val currAcc = secondHalfAccuracy.roundToInt()
        val deltaAcc = delta.roundToInt()
        val summary = "Geri bildirim analizi: Doğruluk %$initAcc'den %$currAcc'ye çıktı ($deltaSign$deltaAcc% değişim)."

        return PersonalizationMetrics(
            totalFeedbackCount = feedbackList.size,
            initialAccuracyPercent = firstHalfAccuracy,
            currentAccuracyPercent = secondHalfAccuracy,
            accuracyDeltaPercent = delta,
            totalCorrectionsCount = totalCorrections,
            totalApprovalsCount = totalApprovals,
            summaryText = summary,
        )
    }

    private fun calculateAccuracy(list: List<KullaniciGeriBildirimi>): Float {
        if (list.isEmpty()) return 100.0f
        val correctCount = list.count { it.orijinalKategori == it.duzeltilenKategori }
        return (correctCount.toFloat() / list.size.toFloat()) * 100.0f
    }
}

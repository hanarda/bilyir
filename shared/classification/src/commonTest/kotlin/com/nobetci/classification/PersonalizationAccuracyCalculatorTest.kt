package com.nobetci.classification

import com.nobetci.domain.Kategori
import com.nobetci.domain.KullaniciGeriBildirimi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PersonalizationAccuracyCalculatorTest {
    @Test
    fun testEmptyFeedbackHistory_Returns100PercentDefaultWithoutCrashing() {
        val metrics = PersonalizationAccuracyCalculator.calculateMetrics(emptyList())

        assertEquals(0, metrics.totalFeedbackCount)
        assertEquals(100.0f, metrics.initialAccuracyPercent)
        assertEquals(100.0f, metrics.currentAccuracyPercent)
        assertEquals(0.0f, metrics.accuracyDeltaPercent)
        assertEquals(0, metrics.totalCorrectionsCount)
        assertEquals(0, metrics.totalApprovalsCount)
    }

    @Test
    fun testRealDatabaseFeedbackHistory_CalculatesAccuracyIncreaseOverTime() {
        val now = System.currentTimeMillis()
        val threeWeeksAgo = now - (21L * 24 * 60 * 60 * 1000)
        val oneWeekAgo = now - (7L * 24 * 60 * 60 * 1000)

        // 1. Hafta (Eski kayıtlar): 1 doğru (👍), 3 yanlış (👎 düzeltme) -> %25 Doğruluk
        val olderFeedback =
            listOf(
                KullaniciGeriBildirimi("1", "n1", Kategori.SOSYAL, Kategori.SOSYAL, threeWeeksAgo),
                KullaniciGeriBildirimi("2", "n2", Kategori.BULTENSEL, Kategori.FIRSAT, threeWeeksAgo + 1000),
                KullaniciGeriBildirimi("3", "n3", Kategori.SOSYAL, Kategori.ACIL, threeWeeksAgo + 2000),
                KullaniciGeriBildirimi("4", "n4", Kategori.SISTEM, Kategori.SOSYAL, threeWeeksAgo + 3000),
            )

        // 2. Hafta (Yeni kayıtlar): 4 doğru (👍), 1 yanlış (👎 düzeltme) -> %80 Doğruluk
        val recentFeedback =
            listOf(
                KullaniciGeriBildirimi("5", "n5", Kategori.ACIL, Kategori.ACIL, oneWeekAgo),
                KullaniciGeriBildirimi("6", "n6", Kategori.FIRSAT, Kategori.FIRSAT, oneWeekAgo + 1000),
                KullaniciGeriBildirimi("7", "n7", Kategori.SOSYAL, Kategori.SOSYAL, oneWeekAgo + 2000),
                KullaniciGeriBildirimi("8", "n8", Kategori.SISTEM, Kategori.SISTEM, oneWeekAgo + 3000),
                KullaniciGeriBildirimi("9", "n9", Kategori.BULTENSEL, Kategori.FIRSAT, oneWeekAgo + 4000),
            )

        val fullHistory = olderFeedback + recentFeedback

        val metrics =
            PersonalizationAccuracyCalculator.calculateMetrics(
                feedbackList = fullHistory,
                currentTimeMs = now,
            )

        assertEquals(9, metrics.totalFeedbackCount)
        assertEquals(25.0f, metrics.initialAccuracyPercent)
        assertEquals(80.0f, metrics.currentAccuracyPercent)
        assertEquals(55.0f, metrics.accuracyDeltaPercent)
        assertEquals(4, metrics.totalCorrectionsCount)
        assertEquals(5, metrics.totalApprovalsCount)
        assertTrue(metrics.summaryText.contains("%25'den %80'ye çıktı (+55% değişim)"))
    }
}

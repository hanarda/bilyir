package com.nobetci.classification

import com.nobetci.aiinference.LlmEngine
import com.nobetci.aiinference.LlmEngineConfig
import com.nobetci.aiinference.ModelManager
import com.nobetci.classification.test.ClassificationEvaluator
import com.nobetci.classification.test.SyntheticDataset
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AccuracyRegressionTest {
    private val mockLlmEngine = LlmEngine(LlmEngineConfig(isMockMode = true))

    private fun createOrchestrator(): NotificationClassifierOrchestrator {
        val mm = ModelManager()
        runTest { mm.downloadOrUpdateModel(simulateSuccessPath = "models/gemma3.bin") }
        return NotificationClassifierOrchestrator(
            llmEngine = mockLlmEngine,
            modelManager = mm,
        )
    }

    @Test
    fun testAccuracyOnSyntheticDataset_ExceedsNinetyPercentThreshold() =
        runTest {
            val report =
                ClassificationEvaluator.evaluate(
                    orchestrator = createOrchestrator(),
                    dataset = SyntheticDataset.testCases,
                )

            // CI Konsoluna ve Rapor Çıktılarına Confusion Matrix Yazdırılması
            println(report.formattedReportText)

            assertEquals(40, report.totalCases, "Test setinde toplam 40 senaryo bulunmalıdır.")
            assertTrue(
                report.accuracyPercentage >= 90.0f,
                "Sınıflandırma doğruluk oranı en az %90 olmalıdır (Gerçekleşen: %${report.accuracyPercentage})",
            )
        }
}

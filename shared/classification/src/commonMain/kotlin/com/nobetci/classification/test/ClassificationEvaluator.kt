package com.nobetci.classification.test

import com.nobetci.classification.NotificationClassifierOrchestrator
import com.nobetci.domain.Kategori

data class EvaluationReport(
    val totalCases: Int,
    val correctCases: Int,
    val accuracyPercentage: Float,
    val layer1Count: Int,
    val layer2Count: Int,
    val confusionMatrix: Map<Kategori, Map<Kategori, Int>>,
    val formattedReportText: String,
)

/**
 * Otomatik regresyon testleri için doğruluk oranı ve Confusion Matrix (Karışıklık Matrisi) hesaplayıcısı.
 */
object ClassificationEvaluator {
    suspend fun evaluate(
        orchestrator: NotificationClassifierOrchestrator,
        dataset: List<NotificationTestCase> = SyntheticDataset.testCases,
    ): EvaluationReport {
        var correctCount = 0
        var layer1Count = 0
        var layer2Count = 0

        val matrixMap = mutableMapOf<Kategori, MutableMap<Kategori, Int>>()
        Kategori.entries.forEach { actual ->
            matrixMap[actual] = mutableMapOf()
            Kategori.entries.forEach { predicted ->
                matrixMap[actual]!![predicted] = 0
            }
        }

        dataset.forEach { testCase ->
            val result =
                orchestrator.siniflandir(
                    bildirimId = testCase.id,
                    paketAdi = testCase.paketAdi,
                    baslik = testCase.baslik,
                    govde = testCase.govde,
                )

            if (result.hangiKatman == com.nobetci.domain.SiniflandirmaKatmani.HEURISTIC) {
                layer1Count++
            } else {
                layer2Count++
            }

            val actual = testCase.expectedKategori
            val predicted = result.kategori

            val currentVal = matrixMap[actual]!![predicted] ?: 0
            matrixMap[actual]!![predicted] = currentVal + 1

            if (actual == predicted) {
                correctCount++
            }
        }

        val accuracy = if (dataset.isNotEmpty()) (correctCount.toFloat() / dataset.size) * 100f else 0f

        val formattedReport =
            buildString {
                appendLine("=========================================================================")
                appendLine("                   NÖBETÇİ BİLDİRİM SINIFLANDIRMA RAPORU                ")
                appendLine("=========================================================================")
                appendLine("Toplam Test Senaryosu : ${dataset.size}")
                appendLine("Doğru Tahmin Sayısı   : $correctCount")
                appendLine("Genel Doğruluk Oranı  : %${accuracy.formatTwoDecimals()}")
                appendLine(
                    "Katman 1 (Heuristic)  : $layer1Count (%${((layer1Count.toFloat() / dataset.size) * 100).formatTwoDecimals()})",
                )
                appendLine(
                    "Katman 2 (LLM Engine) : $layer2Count (%${((layer2Count.toFloat() / dataset.size) * 100).formatTwoDecimals()})",
                )
                appendLine("-------------------------------------------------------------------------")
                appendLine("                      CONFUSION MATRIX (KARIŞIKLIK MATRİSİ)              ")
                appendLine("-------------------------------------------------------------------------")
                appendLine(
                    "Gerçek \\ Tahmin | " +
                        Kategori.entries.joinToString(" | ") {
                            it.name.padEnd(9)
                        },
                )
                appendLine("-".repeat(73))

                Kategori.entries.forEach { actual ->
                    val rowStr =
                        Kategori.entries.joinToString(" | ") { predicted ->
                            val count = matrixMap[actual]!![predicted] ?: 0
                            count.toString().padEnd(9)
                        }
                    appendLine("${actual.name.padEnd(16)}| $rowStr")
                }
                appendLine("=========================================================================")
            }

        return EvaluationReport(
            totalCases = dataset.size,
            correctCases = correctCount,
            accuracyPercentage = accuracy,
            layer1Count = layer1Count,
            layer2Count = layer2Count,
            confusionMatrix = matrixMap,
            formattedReportText = formattedReport,
        )
    }

    private fun Float.formatTwoDecimals(): String {
        val multiplied = (this * 100).toInt()
        val intPart = multiplied / 100
        val decPart = multiplied % 100
        val decStr = if (decPart < 10) "0$decPart" else "$decPart"
        return "$intPart.$decStr"
    }
}

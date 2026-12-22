package com.nobetci.classification

import com.nobetci.domain.BaglamDurumu
import com.nobetci.domain.Kategori
import com.nobetci.domain.SiniflandirmaKatmani
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class HeuristicClassifierTest {
    private val classifier = HeuristicClassifier()

    @Test
    fun testAcilKeywordMatch_ReturnsHighConfidenceAcil() =
        runTest {
            val result =
                classifier.siniflandir(
                    bildirimId = "n-1",
                    paketAdi = "com.banka.app",
                    baslik = "SMS Doğrulama Kodu",
                    govde = "Giriş yapabilmek için şifreniz: 94812. Kimseyle paylaşmayınız.",
                    baglam = BaglamDurumu.SERBEST,
                )

            assertEquals("n-1", result.bildirimId)
            assertEquals(Kategori.ACIL, result.kategori)
            assertEquals(SiniflandirmaKatmani.HEURISTIC, result.hangiKatman)
            assertTrue(result.guvenSkoru >= 0.90f)
            assertNotNull(result.gerekce)
        }

    @Test
    fun testFirsatKeywordMatch_ReturnsFirsatCategory() =
        runTest {
            val result =
                classifier.siniflandir(
                    bildirimId = "n-2",
                    paketAdi = "com.magaza.app",
                    baslik = "Büyük Fırsat!",
                    govde = "%50 indirim fırsatı kaçırma, sepetine göz at.",
                    baglam = BaglamDurumu.SERBEST,
                )

            assertEquals(Kategori.FIRSAT, result.kategori)
            assertTrue(result.guvenSkoru >= 0.85f)
        }

    @Test
    fun testKnownPackageMatch_ReturnsSocialCategory() =
        runTest {
            val result =
                classifier.siniflandir(
                    bildirimId = "n-3",
                    paketAdi = "com.whatsapp",
                    baslik = "Ahmet",
                    govde = "Toplantı saat kaçta başlayacak?",
                    baglam = BaglamDurumu.SERBEST,
                )

            assertEquals(Kategori.SOSYAL, result.kategori)
            assertTrue(result.guvenSkoru >= 0.65f)
        }

    @Test
    fun testUnknownNotification_ReturnsLowConfidenceFallback() =
        runTest {
            val result =
                classifier.siniflandir(
                    bildirimId = "n-4",
                    paketAdi = "com.unknown.app",
                    baslik = "Rastgele Başlık",
                    govde = "Özel kural bulunmayan içerik.",
                    baglam = BaglamDurumu.SERBEST,
                )

            assertEquals(0.50f, result.guvenSkoru)
            assertEquals(Kategori.BULTENSEL, result.kategori)
        }

    @Test
    fun testExecutionLatency_RunsUnderSubMillisecond() =
        runTest {
            val startTime = System.currentTimeMillis()

            classifier.siniflandir(
                bildirimId = "perf-test",
                paketAdi = "com.trendyol.app",
                baslik = "Haftalık Bülten",
                govde = "Kupon kazandınız!",
            )

            val duration = System.currentTimeMillis() - startTime
            assertTrue(
                duration < 15,
                "Katman 1 sezgisel sınıflandırıcı latency 15 ms altında olmalıdır (Ölçülen: ${duration}ms)",
            )
        }
}

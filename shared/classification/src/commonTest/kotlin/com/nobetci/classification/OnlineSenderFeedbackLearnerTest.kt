package com.nobetci.classification

import com.nobetci.domain.Kategori
import com.nobetci.domain.KullaniciGeriBildirimi
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OnlineSenderFeedbackLearnerTest {
    private val learner = OnlineSenderFeedbackLearner(correctionThreshold = 5)
    private val classifier = HeuristicClassifier(feedbackLearner = learner)

    @Test
    fun testBeforeThreshold_OriginalCategoryRemainsDefault() =
        runTest {
            val testPkg = "com.custom.app"

            // İlk sınıflandırma: paket kuralı yok, belirsiz -> BULTENSEL
            val initialResult =
                classifier.siniflandir(
                    bildirimId = "n-1",
                    paketAdi = testPkg,
                    baslik = "Özel Bildirim",
                    govde = "İçerik detayı",
                )
            assertEquals(Kategori.BULTENSEL, initialResult.kategori)

            // Art arda 4 adet "Düzeltme" geri bildirimi gönder (BULTENSEL -> FIRSAT)
            for (i in 1..4) {
                learner.recordFeedback(
                    paketAdi = testPkg,
                    feedback =
                        KullaniciGeriBildirimi(
                            id = "gb-$i",
                            bildirimId = "n-$i",
                            orijinalKategori = Kategori.BULTENSEL,
                            duzeltilenKategori = Kategori.FIRSAT,
                            zamanDamgasi = System.currentTimeMillis(),
                        ),
                )
            }

            // 4 geri bildirim sonrası henüz 5 eşiğine ulaşılmadı
            assertNull(learner.getLearnedCategory(testPkg))
            assertEquals(4, learner.getCorrectionCount(testPkg, Kategori.FIRSAT))

            val resultAfter4 =
                classifier.siniflandir(
                    bildirimId = "n-5",
                    paketAdi = testPkg,
                    baslik = "Özel Bildirim",
                    govde = "İçerik detayı",
                )
            assertEquals(Kategori.BULTENSEL, resultAfter4.kategori)
        }

    @Test
    fun testReaching5ConsecutiveCorrections_ChangesDefaultCategory() =
        runTest {
            val testPkg = "com.whatsapp"

            // com.whatsapp varsayılan olarak SOSYAL kategorisindedir
            val initialResult =
                classifier.siniflandir(
                    bildirimId = "n-10",
                    paketAdi = testPkg,
                    baslik = "İş Grubu",
                    govde = "Toplantı notu",
                )
            assertEquals(Kategori.SOSYAL, initialResult.kategori)

            // Kullanıcı aynı gönderenden (com.whatsapp) art arda 5 kez SOSYAL -> ACIL düzeltmesi yapıyor
            for (i in 1..5) {
                learner.recordFeedback(
                    paketAdi = testPkg,
                    feedback =
                        KullaniciGeriBildirimi(
                            id = "gb-whatsapp-$i",
                            bildirimId = "n-whatsapp-$i",
                            orijinalKategori = Kategori.SOSYAL,
                            duzeltilenKategori = Kategori.ACIL,
                            zamanDamgasi = System.currentTimeMillis(),
                        ),
                )
            }

            // 5 art arda düzeltme sonrası o göndericinin varsayılan tahmini ACIL olmalıdır
            val learnedCat = learner.getLearnedCategory(testPkg)
            assertEquals(Kategori.ACIL, learnedCat)

            val resultAfter5 =
                classifier.siniflandir(
                    bildirimId = "n-11",
                    paketAdi = testPkg,
                    baslik = "İş Grubu",
                    govde = "Toplantı notu",
                )

            assertEquals(Kategori.ACIL, resultAfter5.kategori)
            assertEquals(0.95f, resultAfter5.guvenSkoru)
            assertTrue(resultAfter5.gerekce.contains("Öğrenilmiş gönderici kuralı"))
        }

    @Test
    fun testThumbsUp_ResetsCorrectionCounters() =
        runTest {
            val testPkg = "com.trendyol.app"

            // 3 adet yanlış geri bildirimi ver
            for (i in 1..3) {
                learner.recordFeedback(
                    paketAdi = testPkg,
                    feedback =
                        KullaniciGeriBildirimi(
                            id = "gb-$i",
                            bildirimId = "n-$i",
                            orijinalKategori = Kategori.FIRSAT,
                            duzeltilenKategori = Kategori.ACIL,
                            zamanDamgasi = System.currentTimeMillis(),
                        ),
                )
            }
            assertEquals(3, learner.getCorrectionCount(testPkg, Kategori.ACIL))

            // Kullanıcı 1 adet 👍 (onay) veriyor
            learner.recordFeedback(
                paketAdi = testPkg,
                feedback =
                    KullaniciGeriBildirimi(
                        id = "gb-thumbs-up",
                        bildirimId = "n-approved",
                        orijinalKategori = Kategori.FIRSAT,
                        duzeltilenKategori = Kategori.FIRSAT,
                        zamanDamgasi = System.currentTimeMillis(),
                    ),
            )

            // Sayaç sıfırlanmalıdır
            assertEquals(0, learner.getCorrectionCount(testPkg, Kategori.ACIL))
            assertNull(learner.getLearnedCategory(testPkg))
        }
}

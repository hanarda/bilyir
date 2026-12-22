package com.nobetci.classification

import com.nobetci.aiinference.LlmEngine
import com.nobetci.aiinference.LlmEngineConfig
import com.nobetci.aiinference.ModelManager
import com.nobetci.domain.BaglamDurumu
import com.nobetci.domain.Kategori
import com.nobetci.domain.SiniflandirmaKatmani
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NotificationClassifierOrchestratorTest {
    private val mockLlmEngine = LlmEngine(LlmEngineConfig(isMockMode = true))

    private fun createReadyOrchestrator(): NotificationClassifierOrchestrator {
        val mm = ModelManager(initialReady = false)
        runTest { mm.downloadOrUpdateModel(simulateSuccessPath = "models/gemma3.bin") }
        return NotificationClassifierOrchestrator(
            llmEngine = mockLlmEngine,
            modelManager = mm,
        )
    }

    @Test
    fun testHighConfidenceNotification_StaysInLayer1() =
        runTest {
            val orchestrator = createReadyOrchestrator()
            val result =
                orchestrator.siniflandir(
                    bildirimId = "n-100",
                    paketAdi = "com.whatsapp",
                    baslik = "Ahmet",
                    govde = "Toplantı linkini paylaşır mısın?",
                    baglam = BaglamDurumu.SERBEST,
                )

            assertEquals(SiniflandirmaKatmani.HEURISTIC, result.hangiKatman)
            assertEquals(Kategori.SOSYAL, result.kategori)
            assertTrue(result.guvenSkoru >= 0.70f)
        }

    @Test
    fun testAmbiguousNotification_FallsBackToLayer2Llm_WhenModelReady() =
        runTest {
            val orchestrator = createReadyOrchestrator()
            val result =
                orchestrator.siniflandir(
                    bildirimId = "n-101",
                    paketAdi = "com.bilinmeyen.app",
                    baslik = "Aylık İnceleme Raporu",
                    govde = "Gözden geçirmeniz önerilir.",
                    baglam = BaglamDurumu.SERBEST,
                )

            assertEquals(SiniflandirmaKatmani.LLM_ON_DEVICE, result.hangiKatman)
            assertTrue(result.gerekce.contains("Gemma 3 270M"))
        }

    @Test
    fun testAmbiguousNotification_GracefulFallbackToLayer1_WhenModelNotDownloaded() =
        runTest {
            val unreadyModelManager = ModelManager(initialReady = false) // NotDownloaded state
            val orchestrator =
                NotificationClassifierOrchestrator(
                    llmEngine = mockLlmEngine,
                    modelManager = unreadyModelManager,
                )

            val result =
                orchestrator.siniflandir(
                    bildirimId = "n-102",
                    paketAdi = "com.bilinmeyen.app",
                    baslik = "Aylık İnceleme Raporu",
                    govde = "Gözden geçirmeniz önerilir.",
                    baglam = BaglamDurumu.SERBEST,
                )

            assertEquals(SiniflandirmaKatmani.HEURISTIC, result.hangiKatman)
            assertTrue(result.gerekce.contains("Model henüz hazır değil"))
            assertEquals(1, orchestrator.getModelNotReadyFallbackCount())
        }

    @Test
    fun testSyntheticNotificationDataset_Layer2FallbackRatioIsBetween10And15Percent() =
        runTest {
            val testData =
                listOf(
                    // Sosyal Bildirimler (Katman 1 - 7 adet)
                    Triple("com.whatsapp", "Mehmet", "Neredesin?"),
                    Triple("org.telegram.messenger", "Yazılım Grubu", "Toplantı linki paylaşıldı"),
                    Triple("com.instagram.android", "Ayşe", "Fotoğrafını beğendi"),
                    Triple("com.twitter.android", "Trendler", "Günün öne çıkan konuları"),
                    Triple("com.facebook.orca", "Can", "Sana bir mesaj gönderdi"),
                    Triple("com.whatsapp", "Aile Grubu", "Akşam yemeği saat 8'de"),
                    Triple("com.instagram.android", "Zeynep", "Seni bir hikayede etiketledi"),
                    // Finans / Güvenlik Bildirimleri (Katman 1 - 4 adet)
                    Triple("com.banka.app", "SMS Doğrulama Kodu", "Tek kullanımlık şifreniz: 58291"),
                    Triple("com.isbank.iscep", "Güvenlik Uyarısı", "Yeni cihazdan giriş yapıldı"),
                    Triple("com.garanti.pasaj", "Kredi Kartı Harcaması", "150 TL harcama yapıldı"),
                    Triple("com.akbank.android", "Şifre Sıfırlama", "Parola sıfırlama talebiniz alındı"),
                    // Alışveriş / Fırsat Bildirimleri (Katman 1 - 4 adet)
                    Triple("com.trendyol.app", "Süper Fırsat", "%50 indirim sepette seni bekliyor"),
                    Triple("com.hepsiburada", "Kargo Bedava", "Bugüne özel kargo bedava fırsatı"),
                    Triple("com.getir", "Fırsat İndirimi", "50 TL üzeri siparişe 20 TL indirim"),
                    Triple("com.amazon.mShop.android.shopping", "Sipariş Kargoya Verildi", "Kargonuz yola çıktı"),
                    // Sistem Bildirimleri (Katman 1 - 3 adet)
                    Triple("android", "Yazılım Güncellemesi", "Paket hazır, yüklemek için dokunun"),
                    Triple("com.android.systemui", "Pil Tasarrufu", "Pil seviyesi %15 altına düştü"),
                    Triple("com.google.android.gms", "Depolama Alanı Doluyor", "Cihazınızda az yer kaldı"),
                    // Belirsiz Bildirimler (Katman 2 LLM'e düşecek - 2 adet -> %10 devir oranı)
                    Triple("com.custom.notes", "Çalışma Notu", "Detaylı analiz dokümanı ektedir"),
                    Triple("com.random.app", "Bilgilendirme", "Performans düzenlemesi yapılmıştır"),
                )

            val orchestratorInstance = createReadyOrchestrator()

            testData.forEachIndexed { index, (pkg, title, body) ->
                orchestratorInstance.siniflandir(
                    bildirimId = "synth-$index",
                    paketAdi = pkg,
                    baslik = title,
                    govde = body,
                )
            }

            val total = orchestratorInstance.getTotalClassifications()
            val layer2Count = orchestratorInstance.getLayer2FallbackCount()
            val ratio = orchestratorInstance.getLayer2FallbackRatio()

            assertEquals(20, total)
            assertEquals(2, layer2Count)
            assertTrue(
                ratio >= 0.10f && ratio <= 0.15f,
                "Katman 2 devir oranı %10 ile %15 arasında olmalıdır (Gerçekleşen: %${(ratio * 100).toInt()})",
            )
        }
}

package com.nobetci.rulesengine

import com.nobetci.data.repository.InMemoryBildirimRepository
import com.nobetci.data.repository.InMemoryKuralRepository
import com.nobetci.data.repository.InMemoryVipRepository
import com.nobetci.domain.BildirimOlayi
import com.nobetci.domain.Kategori
import com.nobetci.domain.SiniflandirmaKatmani
import com.nobetci.domain.VipKisi
import com.nobetci.domain.VipTip
import kotlinx.coroutines.runBlocking
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class NotificationPipelineTest {
    private lateinit var vipRepo: InMemoryVipRepository
    private lateinit var kuralRepo: InMemoryKuralRepository
    private lateinit var bildirimRepo: InMemoryBildirimRepository
    private lateinit var pipeline: NotificationPipeline

    @BeforeTest
    fun setup() {
        vipRepo = InMemoryVipRepository()
        kuralRepo = InMemoryKuralRepository()
        bildirimRepo = InMemoryBildirimRepository()

        val engine = Katman1AcilKuralEngine(vipRepo, kuralRepo)
        pipeline = NotificationPipeline(engine, bildirimRepo)
    }

    @Test
    fun testPipelineClassifiesVipAndSavesToRepo() =
        runBlocking {
            vipRepo.vipEkle(
                VipKisi(
                    id = "v1",
                    ad = "Mesajlar",
                    paketAdiVeyaIdentifier = "com.google.android.apps.messaging",
                    tip = VipTip.UYGULAMA,
                    eklendigiZaman = 1000L,
                    aktifMi = true,
                ),
            )

            val olay =
                BildirimOlayi(
                    id = "evt-1",
                    paketAdi = "com.google.android.apps.messaging",
                    baslikHash = "h1",
                    govdeHash = "h2",
                    metinUzunlugu = 25,
                    zamanDamgasi = 2000L,
                )

            val sonuc = pipeline.isleVeKaydet("Ahmet", "Acil beni ara!", olay)

            assertEquals(Kategori.ACIL, sonuc.kategori)
            assertEquals(SiniflandirmaKatmani.VIP_ACIL_KURALI, sonuc.hangiKatman)

            val stored = bildirimRepo.tumBildirimleriGetir()
            assertEquals(1, stored.size)
            assertEquals("evt-1", stored[0].first.id)
            assertEquals(Kategori.ACIL, stored[0].second.kategori)
        }

    @Test
    fun testPipelineClassifiesDefaultAndSavesToRepo() =
        runBlocking {
            val olay =
                BildirimOlayi(
                    id = "evt-2",
                    paketAdi = "com.example.app",
                    baslikHash = "h1",
                    govdeHash = "h2",
                    metinUzunlugu = 10,
                    zamanDamgasi = 2000L,
                )

            val sonuc = pipeline.isleVeKaydet("Haftalık Bülten", "Günün haberleri ve öne çıkan başlıklar", olay)

            assertEquals(Kategori.BULTENSEL, sonuc.kategori)
            assertEquals(SiniflandirmaKatmani.HEURISTIC, sonuc.hangiKatman)

            val stored = bildirimRepo.tumBildirimleriGetir()
            assertEquals(1, stored.size)
            assertEquals("evt-2", stored[0].first.id)
        }

    @Test
    fun testPipelineClassifiesWhatsappAsSocialAndSavesToRepo() =
        runBlocking {
            val olay =
                BildirimOlayi(
                    id = "evt-whatsapp-1",
                    paketAdi = "com.whatsapp",
                    baslikHash = "h1",
                    govdeHash = "h2",
                    metinUzunlugu = 15,
                    zamanDamgasi = 2000L,
                )

            val sonuc = pipeline.isleVeKaydet("Ali", "Merhaba naber?", olay)

            assertEquals(Kategori.SOSYAL, sonuc.kategori)
            assertEquals(SiniflandirmaKatmani.HEURISTIC, sonuc.hangiKatman)

            val stored = bildirimRepo.tumBildirimleriGetir()
            assertEquals(1, stored.size)
            assertEquals("evt-whatsapp-1", stored[0].first.id)
            assertEquals(Kategori.SOSYAL, stored[0].second.kategori)
        }
}

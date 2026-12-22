package com.nobetci.rulesengine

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
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * NBT-022: VIP kişi/uygulama listesi erişim süresi ve anında geçiş (bypass) entegrasyon testi.
 * Kabul kriteri: VIP eşleşmesi olan bir bildirim, hiçbir sınıflandırma beklenmeden anında geçmeli (~0ms hedef).
 */
class VipLatencyTest {
    private lateinit var vipRepo: InMemoryVipRepository
    private lateinit var kuralRepo: InMemoryKuralRepository
    private lateinit var engine: Katman1AcilKuralEngine

    @BeforeTest
    fun setup() {
        vipRepo = InMemoryVipRepository()
        kuralRepo = InMemoryKuralRepository()
        engine = Katman1AcilKuralEngine(vipRepo, kuralRepo)
    }

    @Test
    fun testVipMatchBypassesAllRulesAndReturnsInstantAcil() =
        runBlocking {
            // VIP Uygulaması Ekle (3-5 her koşulda geç ayarı)
            vipRepo.vipEkle(
                VipKisi(
                    id = "vip-app-1",
                    ad = "Garanti Mobil",
                    paketAdiVeyaIdentifier = "com.garanti.cepsubesi",
                    tip = VipTip.UYGULAMA,
                    eklendigiZaman = System.currentTimeMillis(),
                    aktifMi = true,
                ),
            )

            // VIP Kişisi Ekle
            vipRepo.vipEkle(
                VipKisi(
                    id = "vip-contact-1",
                    ad = "Anne",
                    paketAdiVeyaIdentifier = "hash_anne_phone",
                    tip = VipTip.KISI,
                    eklendigiZaman = System.currentTimeMillis(),
                    aktifMi = true,
                ),
            )

            val olayApp =
                BildirimOlayi(
                    id = "evt-vip-1",
                    paketAdi = "com.garanti.cepsubesi",
                    baslikHash = "h1",
                    govdeHash = "h2",
                    metinUzunlugu = 20,
                    zamanDamgasi = System.currentTimeMillis(),
                )

            val startNano = System.nanoTime()
            val resultApp = engine.degerlendir("Garanti", "Para transferi gerçekleşti", olayApp)
            val elapsedMs = (System.nanoTime() - startNano) / 1_000_000.0

            assertNotNull(resultApp)
            assertEquals(Kategori.ACIL, resultApp.kategori)
            assertEquals(SiniflandirmaKatmani.VIP_ACIL_KURALI, resultApp.hangiKatman)
            assertEquals(1.0f, resultApp.guvenSkoru)
            assertTrue(resultApp.gerekce.contains("Garanti Mobil"))

            // Kabul kriteri doğrulama: Gecikme 2 ms'den (hedef ~0ms) kısa olmalı
            assertTrue(elapsedMs < 2.0, "VIP eşleşme süresi $elapsedMs ms oldu, 2 ms altında olmalı!")

            // Kişi bazlı VIP testi (Anne)
            val olayContact =
                BildirimOlayi(
                    id = "evt-vip-2",
                    paketAdi = "com.whatsapp",
                    baslikHash = "h3",
                    govdeHash = "h4",
                    metinUzunlugu = 15,
                    zamanDamgasi = System.currentTimeMillis(),
                    gonderenHash = "hash_anne_phone",
                )

            val resultContact = engine.degerlendir("Anne", "Evde misin?", olayContact)
            assertNotNull(resultContact)
            assertEquals(Kategori.ACIL, resultContact.kategori)
            assertTrue(resultContact.gerekce.contains("Anne"))
        }
}

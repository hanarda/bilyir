package com.nobetci.rulesengine

import com.nobetci.data.repository.InMemoryKuralRepository
import com.nobetci.data.repository.InMemoryVipRepository
import com.nobetci.domain.AcilDurumKurali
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

class Katman1AcilKuralEngineTest {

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
    fun testVipPackageMatchReturnsAcil() = runBlocking {
        vipRepo.vipEkle(
            VipKisi(
                id = "v1",
                ad = "Banka Uygulaması",
                paketAdiVeyaIdentifier = "com.garanti.cepsubesi",
                tip = VipTip.UYGULAMA,
                eklendigiZaman = 1000L,
                aktifMi = true,
            )
        )

        val olay = BildirimOlayi(
            id = "evt-1",
            paketAdi = "com.garanti.cepsubesi",
            baslikHash = "h1",
            govdeHash = "h2",
            metinUzunlugu = 20,
            zamanDamgasi = 2000L,
        )

        val result = engine.degerlendir("Mobil Deniz", "Hesabınıza 5000 TL geldi", olay)
        assertNotNull(result)
        assertEquals(Kategori.ACIL, result.kategori)
        assertEquals(1.0f, result.guvenSkoru)
        assertEquals(SiniflandirmaKatmani.VIP_ACIL_KURALI, result.hangiKatman)
        assertTrue(result.islemSuresiMs >= 1L, "Gerçek platform zamanı ölçülebilmeli")
    }

    @Test
    fun testBuiltInEmergencyMatcherTier1Match() = runBlocking {
        val olay = BildirimOlayi(
            id = "evt-2",
            paketAdi = "com.whatsapp",
            baslikHash = "h1",
            govdeHash = "h2",
            metinUzunlugu = 40,
            zamanDamgasi = 2000L,
        )

        val result = engine.degerlendir("Acil Durum", "Babam hastaneye kaldırıldı polise bildirin", olay)
        assertNotNull(result)
        assertEquals(Kategori.ACIL, result.kategori)
        assertEquals(SiniflandirmaKatmani.VIP_ACIL_KURALI, result.hangiKatman)
        assertTrue(result.gerekce.contains("Acil Durum Ön-Filtresi eşleşti"))
        assertTrue(result.islemSuresiMs >= 1L, "Gerçek platform zamanı ölçülebilmeli")
    }

    @Test
    fun testCustomActiveRuleMatchReturnsAcil() = runBlocking {
        kuralRepo.kuralEkle(
            AcilDurumKurali(
                id = "k1",
                kuralAdi = "Banka OTP Kuralı",
                anahtarKelimeler = listOf("tek kullanımlık şifre", "doğrulama kodu"),
                aktifMi = true,
                olusturulmaZamani = 1000L,
            )
        )

        val olay = BildirimOlayi(
            id = "evt-3",
            paketAdi = "com.sms.app",
            baslikHash = "h1",
            govdeHash = "h2",
            metinUzunlugu = 40,
            zamanDamgasi = 2000L,
        )

        val result = engine.degerlendir("Banka SMS", "Tek kullanımlık şifreniz 482910", olay)
        assertNotNull(result)
        assertEquals(Kategori.ACIL, result.kategori)
        assertTrue(result.gerekce.contains("Banka OTP Kuralı"))
    }

    @Test
    fun testNonEmergencyNotificationReturnsNull() = runBlocking {
        val olay = BildirimOlayi(
            id = "evt-4",
            paketAdi = "com.instagram.android",
            baslikHash = "h1",
            govdeHash = "h2",
            metinUzunlugu = 15,
            zamanDamgasi = 2000L,
        )

        val result = engine.degerlendir("Instagram", "Ahmet fotoğraflarını beğendi", olay)
        assertNull(result)
    }
}

package com.nobetci.rulesengine

import com.nobetci.data.repository.InMemoryBildirimRepository
import com.nobetci.data.repository.InMemoryKuralRepository
import com.nobetci.data.repository.InMemoryVipRepository
import com.nobetci.domain.AcilDurumKurali
import com.nobetci.domain.BaglamDurumu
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
 * NBT-024: Katman Sıralaması Garantisi Entegrasyon Testleri.
 *
 * Kabul Kriteri: VIP ve Acil Durum katmanları (Katman 1), kullanıcının mevcut
 * bağlam durumundan (ODAKLANMIIŞ, TOPLANTI, SÜRÜŞ vb.) bağımsız olarak her koşulda
 * ilk sırada çalışmalı ve bağlamsal ertelemeye uğramadan anında Kategori.ACIL dönmelidir.
 */
class KatmanSiralamasiGarantisiTest {

    private lateinit var vipRepo: InMemoryVipRepository
    private lateinit var kuralRepo: InMemoryKuralRepository
    private lateinit var bildirimRepo: InMemoryBildirimRepository
    private lateinit var pipeline: NotificationPipeline

    @BeforeTest
    fun setup() {
        vipRepo = InMemoryVipRepository()
        kuralRepo = InMemoryKuralRepository()
        bildirimRepo = InMemoryBildirimRepository()

        val katman1Engine = Katman1AcilKuralEngine(vipRepo, kuralRepo)
        pipeline = NotificationPipeline(katman1Engine, bildirimRepo)
    }

    @Test
    fun testVipNotificationBypassesOdaklanmisContext() = runBlocking {
        // VIP Uygulama ekle
        vipRepo.vipEkle(
            VipKisi(
                id = "vip-app-1",
                ad = "Kritik Güvenlik",
                paketAdiVeyaIdentifier = "com.garanti.cepsubesi",
                tip = VipTip.UYGULAMA,
                eklendigiZaman = 1000L,
                aktifMi = true,
            )
        )

        val olay = BildirimOlayi(
            id = "evt-vip-odak",
            paketAdi = "com.garanti.cepsubesi",
            baslikHash = "h1",
            govdeHash = "h2",
            metinUzunlugu = 30,
            zamanDamgasi = 2000L,
        )

        // Odaklanmış (DND / ODAKLANMIŞ) bağlamında dahi VIP bildirimi anında geçmeli
        val sonuc = pipeline.isleVeKaydet(
            rawTitle = "Garanti BBVA",
            rawBody = "Hesabınızdan 10.000 TL transfer yapıldı",
            olay = olay,
            baglam = BaglamDurumu.ODAKLANMIS
        )

        assertNotNull(sonuc)
        assertEquals(Kategori.ACIL, sonuc.kategori)
        assertEquals(SiniflandirmaKatmani.VIP_ACIL_KURALI, sonuc.hangiKatman)
        assertTrue(sonuc.guvenSkoru >= 1.0f)

        val stored = bildirimRepo.tumBildirimleriGetir()
        assertEquals(1, stored.size)
        assertEquals("evt-vip-odak", stored[0].first.id)
        assertEquals(Kategori.ACIL, stored[0].second.kategori)
    }

    @Test
    fun testVipNotificationBypassesToplantiContext() = runBlocking {
        vipRepo.vipEkle(
            VipKisi(
                id = "vip-kisi-1",
                ad = "Eş / Aile",
                paketAdiVeyaIdentifier = "Eş",
                tip = VipTip.KISI,
                eklendigiZaman = 1000L,
                aktifMi = true,
            )
        )

        val olay = BildirimOlayi(
            id = "evt-vip-toplanti",
            paketAdi = "com.whatsapp",
            baslikHash = "h1",
            govdeHash = "h2",
            metinUzunlugu = 20,
            zamanDamgasi = 2000L,
        )

        // Toplantı bağlamında VIP kişiden gelen bildirim ertelenmemeli
        val sonuc = pipeline.isleVeKaydet(
            rawTitle = "Eş",
            rawBody = "Eve gelirken ilacı almayı unutma",
            olay = olay,
            baglam = BaglamDurumu.TOPLANTI
        )

        assertEquals(Kategori.ACIL, sonuc.kategori)
        assertEquals(SiniflandirmaKatmani.VIP_ACIL_KURALI, sonuc.hangiKatman)
    }

    @Test
    fun testTier1EmergencyBypassesOdaklanmisContext() = runBlocking {
        val olay = BildirimOlayi(
            id = "evt-tier1-odak",
            paketAdi = "com.whatsapp",
            baslikHash = "h1",
            govdeHash = "h2",
            metinUzunlugu = 40,
            zamanDamgasi = 2000L,
        )

        // Tier 1 Hayat Güvenliği acil durumu (kalp krizi, ambulans) Odak modunu kırmalı
        val sonuc = pipeline.isleVeKaydet(
            rawTitle = "Acil Çağrı",
            rawBody = "Babam fenalaştı kalbi sıkışıyor hemen ambulans çağırın",
            olay = olay,
            baglam = BaglamDurumu.ODAKLANMIS
        )

        assertEquals(Kategori.ACIL, sonuc.kategori)
        assertEquals(SiniflandirmaKatmani.VIP_ACIL_KURALI, sonuc.hangiKatman)
        assertTrue(sonuc.gerekce.contains("Acil Durum Ön-Filtresi eşleşti"))
    }

    @Test
    fun testTier1EmergencyBypassesSurusContext() = runBlocking {
        val olay = BildirimOlayi(
            id = "evt-tier1-surus",
            paketAdi = "com.whatsapp",
            baslikHash = "h1",
            govdeHash = "h2",
            metinUzunlugu = 40,
            zamanDamgasi = 2000L,
        )

        // Sürüş bağlamında da hayat güvenliği ikazı anında geçmeli
        val sonuc = pipeline.isleVeKaydet(
            rawTitle = "Ev Güvenliği",
            rawBody = "Hırsız var kapıyı zorluyorlar polise haber verin",
            olay = olay,
            baglam = BaglamDurumu.SURUS
        )

        assertEquals(Kategori.ACIL, sonuc.kategori)
        assertEquals(SiniflandirmaKatmani.VIP_ACIL_KURALI, sonuc.hangiKatman)
    }

    @Test
    fun testCustomEmergencyRuleBypassesToplantiContext() = runBlocking {
        kuralRepo.kuralEkle(
            AcilDurumKurali(
                id = "kural-otp",
                kuralAdi = "Banka Şifre Kuralı",
                anahtarKelimeler = listOf("tek kullanımlık şifre", "doğrulama kodu"),
                aktifMi = true,
                olusturulmaZamani = 1000L,
            )
        )

        val olay = BildirimOlayi(
            id = "evt-kural-toplanti",
            paketAdi = "com.sms.app",
            baslikHash = "h1",
            govdeHash = "h2",
            metinUzunlugu = 35,
            zamanDamgasi = 2000L,
        )

        val sonuc = pipeline.isleVeKaydet(
            rawTitle = "SMS İkaz",
            rawBody = "Giriş için tek kullanımlık şifre: 938210",
            olay = olay,
            baglam = BaglamDurumu.TOPLANTI
        )

        assertEquals(Kategori.ACIL, sonuc.kategori)
        assertEquals(SiniflandirmaKatmani.VIP_ACIL_KURALI, sonuc.hangiKatman)
        assertTrue(sonuc.gerekce.contains("Banka Şifre Kuralı"))
    }

    @Test
    fun testNonEmergencySocialNotificationIsHandledByContextualPipeline() = runBlocking {
        val olay = BildirimOlayi(
            id = "evt-sosyal-odak",
            paketAdi = "com.whatsapp",
            baslikHash = "h1",
            govdeHash = "h2",
            metinUzunlugu = 25,
            zamanDamgasi = 2000L,
        )

        // Sıradan sosyal mesaj Katman 1'den geçmez, Katman 2/3 hepsi tarafından SOSYAL olarak işlenir
        val sonuc = pipeline.isleVeKaydet(
            rawTitle = "Mehmet",
            rawBody = "Akşam halı saha maçı var mı?",
            olay = olay,
            baglam = BaglamDurumu.ODAKLANMIS
        )

        assertEquals(Kategori.SOSYAL, sonuc.kategori)
        assertEquals(SiniflandirmaKatmani.HEURISTIC, sonuc.hangiKatman)
    }
}

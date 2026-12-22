package com.nobetci.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DomainModelsTest {
    private val json =
        Json {
            prettyPrint = true
            ignoreUnknownKeys = true
        }

    @Test
    fun testBildirimOlayiSerialization() {
        val olay =
            BildirimOlayi(
                id = "evt-123",
                paketAdi = "com.whatsapp",
                baslikHash = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                govdeHash = "f2ca1bb6c7e907d06dafe4687e579fce76b37e4e93b7605022da52e6ccc26fd2",
                metinUzunlugu = 42,
                zamanDamgasi = 1700000000000L,
                yerelKategori = "msg",
                oncelikSeviyesi = 1,
                gonderenHash = "a1b2c3d4",
                ekMetaVeri = mapOf("channel_id" to "chat_channel", "group_key" to "grp-99"),
            )

        val jsonString = json.encodeToString(olay)
        val deserialized = json.decodeFromString<BildirimOlayi>(jsonString)

        assertEquals(olay, deserialized)
        assertEquals("evt-123", deserialized.id)
        assertEquals("com.whatsapp", deserialized.paketAdi)
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", deserialized.baslikHash)
        assertEquals("f2ca1bb6c7e907d06dafe4687e579fce76b37e4e93b7605022da52e6ccc26fd2", deserialized.govdeHash)
        assertEquals(42, deserialized.metinUzunlugu)

        // Gizlilik kontrolü: Ham metin alanları içermediğini ve JSON çıktısında hash olduğunu doğrula
        assertTrue(jsonString.contains("baslikHash"))
        assertTrue(jsonString.contains("govdeHash"))
        assertFalse(jsonString.contains("hamMetin"))
        assertFalse(jsonString.contains("rawText"))
    }

    @Test
    fun testKategoriSerialization() {
        Kategori.entries.forEach { kategori ->
            val jsonString = json.encodeToString(kategori)
            val deserialized = json.decodeFromString<Kategori>(jsonString)
            assertEquals(kategori, deserialized)
        }
        assertEquals(5, Kategori.entries.size)
    }

    @Test
    fun testBaglamDurumuSerialization() {
        BaglamDurumu.entries.forEach { durum ->
            val jsonString = json.encodeToString(durum)
            val deserialized = json.decodeFromString<BaglamDurumu>(jsonString)
            assertEquals(durum, deserialized)
        }
        assertEquals(4, BaglamDurumu.entries.size)
    }

    @Test
    fun testSiniflandirmaKatmaniSerialization() {
        SiniflandirmaKatmani.entries.forEach { katman ->
            val jsonString = json.encodeToString(katman)
            val deserialized = json.decodeFromString<SiniflandirmaKatmani>(jsonString)
            assertEquals(katman, deserialized)
        }
        assertEquals(4, SiniflandirmaKatmani.entries.size)
    }

    @Test
    fun testSiniflandirmaSonucuSerialization() {
        val sonuc =
            SiniflandirmaSonucu(
                bildirimId = "evt-123",
                kategori = Kategori.ACIL,
                guvenSkoru = 0.95f,
                gerekce = "VIP kişi eşleşmesi (Anne)",
                hangiKatman = SiniflandirmaKatmani.VIP_ACIL_KURALI,
                islemSuresiMs = 2L,
            )

        val jsonString = json.encodeToString(sonuc)
        val deserialized = json.decodeFromString<SiniflandirmaSonucu>(jsonString)

        assertEquals(sonuc, deserialized)
        assertEquals(Kategori.ACIL, deserialized.kategori)
        assertEquals(0.95f, deserialized.guvenSkoru)
        assertEquals(SiniflandirmaKatmani.VIP_ACIL_KURALI, deserialized.hangiKatman)
    }

    @Test
    fun testKullaniciGeriBildirimiSerialization() {
        val geriBildirim =
            KullaniciGeriBildirimi(
                id = "gb-001",
                bildirimId = "evt-123",
                orijinalKategori = Kategori.SOSYAL,
                duzeltilenKategori = Kategori.ACIL,
                zamanDamgasi = 1700000100000L,
                not = "Bu banka güvenlik bildirimiydi",
            )

        val jsonString = json.encodeToString(geriBildirim)
        val deserialized = json.decodeFromString<KullaniciGeriBildirimi>(jsonString)

        assertEquals(geriBildirim, deserialized)
        assertEquals(Kategori.SOSYAL, deserialized.orijinalKategori)
        assertEquals(Kategori.ACIL, deserialized.duzeltilenKategori)
        assertEquals("Bu banka güvenlik bildirimiydi", deserialized.not)
    }

    @Test
    fun testVipKisiSerialization() {
        val vip =
            VipKisi(
                id = "vip-001",
                ad = "Anne",
                paketAdiVeyaIdentifier = "contact-hash-987",
                tip = VipTip.KISI,
                eklendigiZaman = 1700000000000L,
                aktifMi = true,
            )

        val jsonString = json.encodeToString(vip)
        val deserialized = json.decodeFromString<VipKisi>(jsonString)

        assertEquals(vip, deserialized)
        assertEquals("Anne", deserialized.ad)
        assertEquals(VipTip.KISI, deserialized.tip)
        assertTrue(deserialized.aktifMi)
    }

    @Test
    fun testAcilDurumKuraliSerialization() {
        val kural =
            AcilDurumKurali(
                id = "kural-001",
                kuralAdi = "Banka Güvenlik Alarmı",
                anahtarKelimeler = listOf("şüpheli", "doğrulama", "harcama"),
                hedefPaketler = listOf("com.garanti.cepsubesi", "com.akbank.android"),
                aktifMi = true,
                olusturulmaZamani = 1700000000000L,
            )

        val jsonString = json.encodeToString(kural)
        val deserialized = json.decodeFromString<AcilDurumKurali>(jsonString)

        assertEquals(kural, deserialized)
        assertEquals(3, deserialized.anahtarKelimeler.size)
        assertEquals(2, deserialized.hedefPaketler.size)
        assertTrue(deserialized.anahtarKelimeler.contains("şüpheli"))
    }
}

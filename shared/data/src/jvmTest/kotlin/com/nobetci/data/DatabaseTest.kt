package com.nobetci.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.nobetci.data.db.NobetciDatabase
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DatabaseTest {
    private lateinit var database: NobetciDatabase

    @BeforeTest
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        NobetciDatabase.Schema.create(driver)
        database = NobetciDatabase(driver)
    }

    @Test
    fun testBildirimGecmisiCrud() {
        val queries = database.bildirimGecmisiQueries

        // 1. Insert
        queries.insertBildirim(
            id = "evt-001",
            paket_adi = "com.whatsapp",
            baslik_hash = "hash123",
            govde_hash = "hash456",
            metin_uzunlugu = 25,
            zaman_damgasi = 1700000000000L,
            yerel_kategori = "msg",
            oncelik_seviyesi = 1,
            gonderen_hash = "sender-777",
            atanan_kategori = "ACIL",
            guven_skoru = 0.98,
            gerekce = "VIP Kişi Arama",
            hangi_katman = "VIP_ACIL_KURALI",
            islem_suresi_ms = 1,
        )

        // 2. Select All & Select By ID
        val list = queries.selectAll().executeAsList()
        assertEquals(1, list.size)
        assertEquals("evt-001", list[0].id)
        assertEquals("com.whatsapp", list[0].paket_adi)
        assertEquals("ACIL", list[0].atanan_kategori)

        val item = queries.selectById("evt-001").executeAsOneOrNull()
        assertNotNull(item)
        assertEquals("hash123", item.baslik_hash)

        // 3. Select By Kategori
        val acilList = queries.selectByKategori("ACIL").executeAsList()
        assertEquals(1, acilList.size)

        val sosyallList = queries.selectByKategori("SOSYAL").executeAsList()
        assertTrue(sosyallList.isEmpty())

        // 4. Delete By ID
        queries.deleteById("evt-001")
        assertNull(queries.selectById("evt-001").executeAsOneOrNull())
    }

    @Test
    fun testVipKisiCrud() {
        val queries = database.vipKisiQueries

        queries.insertVip(
            id = "vip-001",
            ad = "Anne",
            paket_adi_veya_identifier = "com.whatsapp",
            tip = "KISI",
            eklendigi_zaman = 1700000000000L,
            aktif_mi = 1,
        )

        val allVip = queries.selectAllVip().executeAsList()
        assertEquals(1, allVip.size)
        assertEquals("Anne", allVip[0].ad)
        assertEquals(1, allVip[0].aktif_mi)

        // Update status to inactive
        queries.updateVipStatus(aktif_mi = 0, id = "vip-001")
        val activeVip = queries.selectActiveVip().executeAsList()
        assertTrue(activeVip.isEmpty())

        // Delete
        queries.deleteVipById("vip-001")
        assertTrue(queries.selectAllVip().executeAsList().isEmpty())
    }

    @Test
    fun testAcilDurumKuraliCrud() {
        val queries = database.acilDurumKuraliQueries

        queries.insertKural(
            id = "kural-001",
            kural_adi = "Banka Güvenlik Uyarısı",
            anahtar_kelimeler = "şüpheli,doğrulama,harcama",
            hedef_paketler = "com.garanti.cepsubesi",
            aktif_mi = 1,
            olusturulma_zamani = 1700000000000L,
        )

        val activeKurallar = queries.selectActiveKurallar().executeAsList()
        assertEquals(1, activeKurallar.size)
        assertEquals("Banka Güvenlik Uyarısı", activeKurallar[0].kural_adi)
        assertTrue(activeKurallar[0].anahtar_kelimeler.contains("şüpheli"))

        queries.deleteKuralById("kural-001")
        assertTrue(queries.selectAllKurallar().executeAsList().isEmpty())
    }

    @Test
    fun testKullaniciTercihiCrud() {
        val queries = database.kullaniciTercihiQueries

        queries.insertGeriBildirim(
            id = "gb-001",
            bildirim_id = "evt-001",
            orijinal_kategori = "SOSYAL",
            duzeltilen_kategori = "ACIL",
            zaman_damgasi = 1700000100000L,
            not_metni = "Kritik banka sms'i",
        )

        val list = queries.selectAllGeriBildirim().executeAsList()
        assertEquals(1, list.size)
        assertEquals("SOSYAL", list[0].orijinal_kategori)
        assertEquals("ACIL", list[0].duzeltilen_kategori)

        queries.deleteAllGeriBildirim()
        assertTrue(queries.selectAllGeriBildirim().executeAsList().isEmpty())
    }
}

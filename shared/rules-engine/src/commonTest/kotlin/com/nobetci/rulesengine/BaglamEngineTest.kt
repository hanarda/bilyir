package com.nobetci.rulesengine

import com.nobetci.domain.BaglamDurumu
import com.nobetci.domain.CihazBaglamVerisi
import com.nobetci.domain.TakvimEtkinlik
import kotlin.test.Test
import kotlin.test.assertEquals

class BaglamEngineTest {

    private val engine = BaglamEngine()
    private val baseTime = 1_700_000_000_000L // Referans zaman damgası

    @Test
    fun testMeetingStartingIn5MinutesReturnsToplanti() {
        // 4 dakika sonra başlayacak toplantı (300.000 ms = 5 dk eşiğinin altında)
        val etkinlik = TakvimEtkinlik(
            id = "t-1",
            baslik = "Sprint Planning",
            baslangicZamani = baseTime + (4 * 60 * 1000L),
            bitisZamani = baseTime + (34 * 60 * 1000L),
            toplantiMi = true
        )

        val veriler = CihazBaglamVerisi(takvimEtkinlikleri = listOf(etkinlik))
        val durum = engine.baglamHesapla(veriler, suAnkiZamanMs = baseTime)

        assertEquals(BaglamDurumu.TOPLANTI, durum)
    }

    @Test
    fun testOngoingMeetingReturnsToplanti() {
        // Devam eden toplantı
        val etkinlik = TakvimEtkinlik(
            id = "t-2",
            baslik = "Müşteri Görüşmesi",
            baslangicZamani = baseTime - (10 * 60 * 1000L),
            bitisZamani = baseTime + (20 * 60 * 1000L),
            toplantiMi = true
        )

        val veriler = CihazBaglamVerisi(takvimEtkinlikleri = listOf(etkinlik))
        val durum = engine.baglamHesapla(veriler, suAnkiZamanMs = baseTime)

        assertEquals(BaglamDurumu.TOPLANTI, durum)
    }

    @Test
    fun testMeetingStartingIn15MinutesReturnsSerbest() {
        // 15 dakika sonra başlayacak toplantı (5 dk eşiğinin dışında)
        val etkinlik = TakvimEtkinlik(
            id = "t-3",
            baslik = "Haftalık Birebir",
            baslangicZamani = baseTime + (15 * 60 * 1000L),
            bitisZamani = baseTime + (45 * 60 * 1000L),
            toplantiMi = true
        )

        val veriler = CihazBaglamVerisi(takvimEtkinlikleri = listOf(etkinlik))
        val durum = engine.baglamHesapla(veriler, suAnkiZamanMs = baseTime)

        assertEquals(BaglamDurumu.SERBEST, durum)
    }

    @Test
    fun testDrivingDetectedOrHighSpeedReturnsSurus() {
        val veriler1 = CihazBaglamVerisi(surusTespitEdildiMi = true)
        assertEquals(BaglamDurumu.SURUS, engine.baglamHesapla(veriler1, baseTime))

        val veriler2 = CihazBaglamVerisi(hizKmh = 45.0f)
        assertEquals(BaglamDurumu.SURUS, engine.baglamHesapla(veriler2, baseTime))
    }

    @Test
    fun testDndOrFocusAppReturnsOdaklanmis() {
        val verilerDnd = CihazBaglamVerisi(dndAktifMi = true)
        assertEquals(BaglamDurumu.ODAKLANMIS, engine.baglamHesapla(verilerDnd, baseTime))

        val verilerApp = CihazBaglamVerisi(onPlanPaketAdi = "com.netflix.mediaclient")
        assertEquals(BaglamDurumu.ODAKLANMIS, engine.baglamHesapla(verilerApp, baseTime))
    }

    @Test
    fun testPrecedenceOrderDrivingOverMeetingOverDnd() {
        val etkinlik = TakvimEtkinlik(
            id = "t-4",
            baslik = "Yönetim Kurulu",
            baslangicZamani = baseTime,
            bitisZamani = baseTime + (60 * 60 * 1000L),
            toplantiMi = true
        )

        // Hem Sürüş, Hem Toplantı, Hem DND aktif ➔ SURUS kazanmalı
        val hepsiAktif = CihazBaglamVerisi(
            dndAktifMi = true,
            surusTespitEdildiMi = true,
            takvimEtkinlikleri = listOf(etkinlik)
        )
        assertEquals(BaglamDurumu.SURUS, engine.baglamHesapla(hepsiAktif, baseTime))

        // Hem Toplantı, Hem DND aktif ➔ TOPLANTI kazanmalı
        val toplantiVeDnd = CihazBaglamVerisi(
            dndAktifMi = true,
            surusTespitEdildiMi = false,
            takvimEtkinlikleri = listOf(etkinlik)
        )
        assertEquals(BaglamDurumu.TOPLANTI, engine.baglamHesapla(toplantiVeDnd, baseTime))

        // Sadece DND ➔ ODAKLANMIS
        val sadeceDnd = CihazBaglamVerisi(dndAktifMi = true)
        assertEquals(BaglamDurumu.ODAKLANMIS, engine.baglamHesapla(sadeceDnd, baseTime))

        // Hiçbiri ➔ SERBEST
        val hicbiri = CihazBaglamVerisi()
        assertEquals(BaglamDurumu.SERBEST, engine.baglamHesapla(hicbiri, baseTime))
    }
}

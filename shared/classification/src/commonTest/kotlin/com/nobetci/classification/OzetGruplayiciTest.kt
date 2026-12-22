package com.nobetci.classification

import com.nobetci.domain.BildirimOlayi
import com.nobetci.domain.Kategori
import com.nobetci.domain.SiniflandirmaKatmani
import com.nobetci.domain.SiniflandirmaSonucu
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OzetGruplayiciTest {

    private val gruplayici = OzetGruplayici()

    @Test
    fun testGroupingByPackageNameAndExcludesEmergency() {
        val olay1 = BildirimOlayi("evt-1", "com.twitter.android", "h1", "h2", 10, 1000L)
        val sonuc1 = SiniflandirmaSonucu("evt-1", Kategori.BULTENSEL, 0.9f, "Bülten haberi", SiniflandirmaKatmani.HEURISTIC, 1L)

        val olay2 = BildirimOlayi("evt-2", "com.twitter.android", "h1", "h2", 10, 2000L)
        val sonuc2 = SiniflandirmaSonucu("evt-2", Kategori.BULTENSEL, 0.95f, "Trend başlık", SiniflandirmaKatmani.HEURISTIC, 1L)

        val olay3 = BildirimOlayi("evt-3", "com.whatsapp", "h1", "h2", 10, 1500L)
        val sonuc3 = SiniflandirmaSonucu("evt-3", Kategori.SOSYAL, 0.85f, "Grup mesajı", SiniflandirmaKatmani.HEURISTIC, 1L)

        // ACIL Durum bildirimi — Özete girmemeli!
        val olayAcil = BildirimOlayi("evt-acil", "com.whatsapp", "h1", "h2", 10, 3000L)
        val sonucAcil = SiniflandirmaSonucu("evt-acil", Kategori.ACIL, 1.0f, "VIP Acil", SiniflandirmaKatmani.VIP_ACIL_KURALI, 1L)

        val bildirimListesi: List<Pair<BildirimOlayi, SiniflandirmaSonucu>> = listOf(
            Pair(olay1, sonuc1),
            Pair(olay2, sonuc2),
            Pair(olay3, sonuc3),
            Pair(olayAcil, sonucAcil)
        )

        val rawTextLookup = mapOf(
            "evt-1" to Pair("Yapay Zeka Gelimi", "Gemma 3 yayınlandı"),
            "evt-2" to Pair("Teknoloji Haberleri", "Yeni KMP sürümü çıktı"),
            "evt-3" to Pair("Arkadaşlar Grubu", "Yarın buluşuyor muyuz?")
        )

        val bulten = gruplayici.grupla(bildirimListesi, rawTextLookup, bultenId = "bulten-test-1", suAnkiZamanMs = 5000L)

        // Acil durum hariç 3 öğe kalmalı
        assertEquals(3, bulten.toplamBildirimSayisi)
        assertEquals(2, bulten.gruplar.size)

        // Gruplar en son zaman damgasına göre sıralı olmalı: Twitter (en son 2000L) > WhatsApp (en son 1500L)
        val ilkGrup = bulten.gruplar[0]
        assertEquals("com.twitter.android", ilkGrup.paketAdi)
        assertEquals("X (Twitter)", ilkGrup.grupBasligi)
        assertEquals(2, ilkGrup.toplamSayi)
        assertEquals(2000L, ilkGrup.enSonZamanDamgasi)

        // İkinci Grup: WhatsApp (sadece sosyal olan 1 öğe, acil olan elendi)
        val ikinciGrup = bulten.gruplar[1]
        assertEquals("com.whatsapp", ikinciGrup.paketAdi)
        assertEquals("WhatsApp", ikinciGrup.grupBasligi)
        assertEquals(1, ikinciGrup.toplamSayi)
    }

    @Test
    fun testEmptyInputReturnsEmptyBulletin() {
        val bulten = gruplayici.grupla(emptyList(), bultenId = "bulten-bos")
        assertEquals(0, bulten.toplamBildirimSayisi)
        assertTrue(bulten.gruplar.isEmpty())
    }
}

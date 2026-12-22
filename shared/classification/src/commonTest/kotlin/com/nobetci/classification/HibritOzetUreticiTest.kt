package com.nobetci.classification

import com.nobetci.domain.OzetBulteni
import com.nobetci.domain.OzetGrubu
import com.nobetci.domain.OzetOgesi
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HibritOzetUreticiTest {

    private val uretici = HibritOzetUretici()

    @Test
    fun testDeterministicTemplateNumbersNotHallucinated() = runBlocking {
        val oge1 = OzetOgesi("1", "com.twitter.android", "AI Gelişimi", "Gemma 3 yayınlandı", 1000L)
        val oge2 = OzetOgesi("2", "com.twitter.android", "KMP Güncellemesi", "Kotlin 2.0 hazır", 2000L)
        val oge3 = OzetOgesi("3", "com.whatsapp", "Halı Saha", "Akşam maç var mı?", 1500L)

        val grup1 = OzetGrubu("com.twitter.android", "X (Twitter)", listOf(oge1, oge2), 2000L)
        val grup2 = OzetGrubu("com.whatsapp", "WhatsApp", listOf(oge3), 1500L)

        val bulten = OzetBulteni("bulten-1", 3000L, listOf(grup1, grup2))

        val hibritSonuc = uretici.ozetUret(bulten)

        // Halüsinasyon Kontrolü Doğrulaması:
        // Sayılar deterministik şablondan gelmeli, LLM tarafından değiştirilemez!
        assertEquals(2, hibritSonuc.toplamUygulamaSayisi)
        assertEquals(3, hibritSonuc.toplamBildirimSayisi)
        assertEquals("Bülten Özeti: 2 farklı uygulamadan 3 bildirim birikti.", hibritSonuc.sablonBaslik)
        assertFalse(hibritSonuc.llmKullanildiMi)

        val tamMetin = hibritSonuc.tamMetin
        assertTrue(tamMetin.contains("Bülten Özeti: 2 farklı uygulamadan 3 bildirim birikti."))
        assertTrue(tamMetin.contains("• X (Twitter) (2 bildirim): AI Gelişimi, KMP Güncellemesi"))
        assertTrue(tamMetin.contains("• WhatsApp (1 bildirim): Halı Saha"))
    }

    @Test
    fun testEmptyBulletinReturnsZeroCountSummary() = runBlocking {
        val bosBulten = OzetBulteni("bulten-bos", 1000L, emptyList())
        val hibritSonuc = uretici.ozetUret(bosBulten)

        assertEquals(0, hibritSonuc.toplamUygulamaSayisi)
        assertEquals(0, hibritSonuc.toplamBildirimSayisi)
        assertEquals("Bülten Özeti: Gösterilecek yeni bildirim yok.", hibritSonuc.sablonBaslik)
    }
}

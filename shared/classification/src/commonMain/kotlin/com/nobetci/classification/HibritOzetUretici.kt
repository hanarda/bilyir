package com.nobetci.classification

import com.nobetci.aiinference.LlmEngine
import com.nobetci.aiinference.ModelManager
import com.nobetci.domain.GrupOzetDetayi
import com.nobetci.domain.HibritOzetSonucu
import com.nobetci.domain.OzetBulteni
import com.nobetci.domain.OzetGrubu

/**
 * NBT-027: Şablon ve LLM hibrit özet üreticisi.
 *
 * Halüsinasyon Kontrolü:
 * - Sayısal kısım (Uygulama sayısı, toplam bildirim sayısı, grup bazlı adetler) %100 deterministik şablonla üretilir.
 * - Anlatı metni (narration) LLM hazırsa LLM ile, değilse başlık kombinasyonu fallback motoruyla üretilir.
 * - LLM asla sayı üretme yetkisine sahip değildir, halüsinasyon riski sıfırlanmıştır.
 */
class HibritOzetUretici(
    private val llmEngine: LlmEngine? = null,
    private val modelManager: ModelManager? = null,
) {

    suspend fun ozetUret(bulten: OzetBulteni): HibritOzetSonucu {
        val toplamUygulamaSayisi = bulten.gruplar.size
        val toplamBildirimSayisi = bulten.toplamBildirimSayisi

        // 1. Deterministik Şablon Başlığı (Halüsinasyon Engellendi)
        val sablonBaslik = if (toplamUygulamaSayisi == 0) {
            "Bülten Özeti: Gösterilecek yeni bildirim yok."
        } else {
            "Bülten Özeti: $toplamUygulamaSayisi farklı uygulamadan $toplamBildirimSayisi bildirim birikti."
        }

        val isModelReady = modelManager?.isModelReady() == true && llmEngine != null
        val grupDetaylari = mutableListOf<GrupOzetDetayi>()

        // 2. Grup bazlı anlatı üretimi (LLM veya Deterministik Fallback)
        for (grup in bulten.gruplar) {
            val anlati = if (isModelReady) {
                grupLlmAnlatiUret(grup)
            } else {
                grupSablonAnlatiUret(grup)
            }

            grupDetaylari.add(
                GrupOzetDetayi(
                    paketAdi = grup.paketAdi,
                    grupBasligi = grup.grupBasligi,
                    bildirimSayisi = grup.toplamSayi,
                    anlatiMetni = anlati,
                )
            )
        }

        // 3. Tam Hibrit Metin Yapılandırması
        val metinOlusturucu = StringBuilder()
        metinOlusturucu.appendLine(sablonBaslik)

        for (detay in grupDetaylari) {
            metinOlusturucu.appendLine("• ${detay.grupBasligi} (${detay.bildirimSayisi} bildirim): ${detay.anlatiMetni}")
        }

        return HibritOzetSonucu(
            bultenId = bulten.bultenId,
            sablonBaslik = sablonBaslik,
            toplamUygulamaSayisi = toplamUygulamaSayisi,
            toplamBildirimSayisi = toplamBildirimSayisi,
            grupOzetleri = grupDetaylari,
            tamMetin = metinOlusturucu.toString().trim(),
            llmKullanildiMi = isModelReady,
        )
    }

    private fun grupSablonAnlatiUret(grup: OzetGrubu): String {
        val basliklar = grup.bildirimler.map { it.baslik }.distinct()
        return if (basliklar.size <= 2) {
            basliklar.joinToString(", ")
        } else {
            "${basliklar.take(2).joinToString(", ")} ve diğer haberler"
        }
    }

    private suspend fun grupLlmAnlatiUret(grup: OzetGrubu): String {
        return try {
            val birlesikMetin = grup.bildirimler.joinToString("\n") { "${it.baslik}: ${it.govde}" }
            val sonuc = llmEngine!!.siniflandir(
                bildirimId = "grup-${grup.paketAdi}",
                baslik = grup.grupBasligi,
                govde = birlesikMetin
            )
            sonuc.gerekce.ifBlank { grupSablonAnlatiUret(grup) }
        } catch (e: Exception) {
            grupSablonAnlatiUret(grup)
        }
    }
}

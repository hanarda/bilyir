package com.nobetci.classification

import com.nobetci.domain.BildirimOlayi
import com.nobetci.domain.Kategori
import com.nobetci.domain.OzetBulteni
import com.nobetci.domain.OzetGrubu
import com.nobetci.domain.OzetOgesi
import com.nobetci.domain.SiniflandirmaSonucu
import com.nobetci.domain.currentTimeMillis

/**
 * NBT-026: Ertelenmiş bültensel bildirimleri kaynak uygulama ve konuya göre gruplayan algoritma.
 */
class OzetGruplayici {

    /**
     * Veritabanından çekilen bildirim ve sınıflandırma çiftlerini özet bülteni gruplarına dönüştürür.
     * Acil durumlar (Kategori.ACIL) anında iletildiği için özet gruplamasına DAHİL EDİLMEZ.
     *
     * @param bildirimListesi BildirimOlayi ve SiniflandirmaSonucu çiftleri
     * @param rawTextLookup Bildirim baslik ve govde metinleri haritası (bildirimId -> Pair<Baslik, Govde>)
     * @param bultenId Üretilen bültenin eşsiz kimliği
     * @param suAnkiZamanMs Bülten oluşturulma zaman damgası
     * @return Gruplanmış OzetBulteni
     */
    fun grupla(
        bildirimListesi: List<Pair<BildirimOlayi, SiniflandirmaSonucu>>,
        rawTextLookup: Map<String, Pair<String, String>> = emptyMap(),
        bultenId: String = "bulten-${currentTimeMillis()}",
        suAnkiZamanMs: Long = currentTimeMillis(),
    ): OzetBulteni {

        // 1. Acil Durum bildirimi olmayan bültensel/özetlenebilir öğeleri filtrele
        val ozetlenebilirOğeler = bildirimListesi.filter { (_, sonuc) ->
            sonuc.kategori != Kategori.ACIL
        }

        if (ozetlenebilirOğeler.isEmpty()) {
            return OzetBulteni(
                bultenId = bultenId,
                olusturulmaZamani = suAnkiZamanMs,
                gruplar = emptyList(),
            )
        }

        // 2. Paket adına göre grupla
        val paketGruplari = ozetlenebilirOğeler.groupBy { (olay, _) -> olay.paketAdi }

        val ozetGruplari = paketGruplari.map { (paketAdi, ogeler) ->
            val ozetOgeleri = ogeler.map { (olay, sonuc) ->
                val (baslik, govde) = rawTextLookup[olay.id]
                    ?: Pair("Bildirim", "${sonuc.kategori.name} kategorisinde bildirim")

                OzetOgesi(
                    bildirimId = olay.id,
                    paketAdi = olay.paketAdi,
                    baslik = baslik,
                    govde = govde,
                    zamanDamgasi = olay.zamanDamgasi,
                    deepLinkUri = com.nobetci.domain.DeepLinkGenerator.buildItemDeepLink(bultenId, olay.id),
                )
            }.sortedByDescending { it.zamanDamgasi }

            val enSonZaman = ozetOgeleri.maxOfOrNull { it.zamanDamgasi } ?: suAnkiZamanMs
            val grupBasligi = paketAdiFormatla(paketAdi)

            OzetGrubu(
                paketAdi = paketAdi,
                grupBasligi = grupBasligi,
                bildirimler = ozetOgeleri,
                enSonZamanDamgasi = enSonZaman,
            )
        }.sortedByDescending { it.enSonZamanDamgasi }

        return OzetBulteni(
            bultenId = bultenId,
            olusturulmaZamani = suAnkiZamanMs,
            gruplar = ozetGruplari,
        )
    }

    /**
     * Paket adlarını insan tarafından okunabilir uygulama başlıklarına çevirir.
     */
    private fun paketAdiFormatla(paketAdi: String): String {
        return when (paketAdi.lowercase()) {
            "com.twitter.android", "com.twitter", "x.com" -> "X (Twitter)"
            "com.instagram.android" -> "Instagram"
            "com.whatsapp" -> "WhatsApp"
            "com.google.android.youtube", "com.youtube" -> "YouTube"
            "com.medium.reader" -> "Medium"
            "com.linkedin.android" -> "LinkedIn"
            "com.shopping.app", "com.trendyol.app" -> "Trendyol"
            else -> {
                val lastPart = paketAdi.split('.').lastOrNull() ?: paketAdi
                lastPart.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            }
        }
    }
}

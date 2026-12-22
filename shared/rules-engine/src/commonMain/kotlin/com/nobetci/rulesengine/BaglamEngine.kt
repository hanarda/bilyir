package com.nobetci.rulesengine

import com.nobetci.domain.BaglamDurumu
import com.nobetci.domain.CihazBaglamVerisi
import com.nobetci.domain.currentTimeMillis

/**
 * NBT-025: Sensör, DND, ön plan uygulaması ve takvim verilerinden BaglamDurumu hesaplayan karar motoru.
 */
class BaglamEngine(
    private val toplantiOncesiEsikMs: Long = TOPLANTI_ONCESI_ESIK_DEFAULT_MS,
    private val surusHizEsigiKmh: Float = SURUS_HIZ_ESIGI_DEFAULT_KMH,
    private val odakPaketleri: Set<String> = DEFAULT_ODAK_PAKETLERI,
) {

    /**
     * Verilen cihaz verileri ve şu anki zamana göre BaglamDurumu hesaplar.
     *
     * @param veriler Cihaz sensör ve takvim verisi
     * @param suAnkiZamanMs İsteğe bağlı zaman damgası (testler için parametrik, varsayılan platform zamanı)
     * @return Hesaplanan BaglamDurumu
     */
    fun baglamHesapla(
        veriler: CihazBaglamVerisi,
        suAnkiZamanMs: Long = currentTimeMillis(),
    ): BaglamDurumu {

        // 1. Sürüş Kontrolü (Hayati öncelikli güvenlik bağlamı)
        if (veriler.surusTespitEdildiMi || veriler.hizKmh >= surusHizEsigiKmh) {
            return BaglamDurumu.SURUS
        }

        // 2. Takvim Toplantısı Kontrolü (Devam eden veya 5 dk içinde başlayacak toplantı)
        val yaklasanVeyaDevamEdenToplantiVarMi = veriler.takvimEtkinlikleri.any { etkinlik ->
            if (!etkinlik.toplantiMi) return@any false

            val devamEdiyorMu = suAnkiZamanMs in etkinlik.baslangicZamani until etkinlik.bitisZamani
            val yaklasiyorMu = (etkinlik.baslangicZamani - suAnkiZamanMs) in 0..toplantiOncesiEsikMs

            devamEdiyorMu || yaklasiyorMu
        }

        if (yaklasanVeyaDevamEdenToplantiVarMi) {
            return BaglamDurumu.TOPLANTI
        }

        // 3. Odaklanmış / DND / Tam Ekran Oyun-Video Uygulaması Kontrolü
        val odakUygulamasiAciikMi = veriler.onPlanPaketAdi != null && odakPaketleri.contains(veriler.onPlanPaketAdi)
        if (veriler.dndAktifMi || odakUygulamasiAciikMi) {
            return BaglamDurumu.ODAKLANMIS
        }

        // 4. Varsayılan Serbest Mod
        return BaglamDurumu.SERBEST
    }

    companion object {
        const val TOPLANTI_ONCESI_ESIK_DEFAULT_MS = 5 * 60 * 1000L // 5 dakika (300.000 ms)
        const val SURUS_HIZ_ESIGI_DEFAULT_KMH = 20.0f // 20 km/h üstü sürüş tespiti

        val DEFAULT_ODAK_PAKETLERI: Set<String> = setOf(
            "com.netflix.mediaclient",
            "com.pubg.krmobile",
            "com.google.android.youtube",
            "com.adobe.reader",
            "com.microsoft.teams",
            "com.duolingo",
            "org.coursera.app"
        )
    }
}

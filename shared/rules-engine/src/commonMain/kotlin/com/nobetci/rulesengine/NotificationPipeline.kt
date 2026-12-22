package com.nobetci.rulesengine

import com.nobetci.classification.NotificationClassifierOrchestrator
import com.nobetci.domain.BaglamDurumu
import com.nobetci.domain.BildirimOlayi
import com.nobetci.domain.SiniflandirmaSonucu
import com.nobetci.domain.repository.BildirimRepository

/**
 * Tüm sınıflandırma katmanlarını (Katman 1 VIP/Acil -> Katman 2 Sezgisel/Geri Bildirim -> Katman 3 LLM)
 * sırayla çalıştıran ve sonucu veritabanına kaydeden merkezi pipeline.
 */
class NotificationPipeline(
    private val katman1Engine: Katman1AcilKuralEngine,
    private val bildirimRepository: BildirimRepository,
    private val orchestrator: NotificationClassifierOrchestrator = NotificationClassifierOrchestrator(),
) {
    /**
     * Gelen bildirimi işler, sınıflandırır ve saklar.
     *
     * @param rawTitle Ham bildirim başlığı
     * @param rawBody Ham bildirim gövdesi
     * @param olay Hash'lenmiş BildirimOlayi
     * @return Sınıflandırma sonucu
     */
    suspend fun isleVeKaydet(
        rawTitle: String,
        rawBody: String,
        olay: BildirimOlayi,
        baglam: BaglamDurumu = BaglamDurumu.SERBEST,
    ): SiniflandirmaSonucu {
        // 1. Katman 1 — VIP & Acil Durum Kural Değerlendirmesi (< 2 ms)
        val katman1Sonuc = katman1Engine.degerlendir(rawTitle, rawBody, olay)
        if (katman1Sonuc != null) {
            bildirimRepository.bildirimKaydet(olay, katman1Sonuc)
            return katman1Sonuc
        }

        // 2. Katman 2 & 3 — Sezgisel Kural Motoru (WhatsApp/Sosyal/Fırsat/Sistem) & Cihaz içi LLM Orkestratörü
        val sonuc =
            orchestrator.siniflandir(
                bildirimId = olay.id,
                paketAdi = olay.paketAdi,
                baslik = rawTitle,
                govde = rawBody,
                baglam = baglam,
            )

        bildirimRepository.bildirimKaydet(olay, sonuc)
        return sonuc
    }
}

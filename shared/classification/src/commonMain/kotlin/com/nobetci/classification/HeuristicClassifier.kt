package com.nobetci.classification

import com.nobetci.domain.BaglamDurumu
import com.nobetci.domain.Kategori
import com.nobetci.domain.SiniflandirmaKatmani
import com.nobetci.domain.SiniflandirmaSonucu
import kotlin.time.TimeSource

/**
 * Katman 1 — LLM bağımlılığı olmadan çalışan milisaniyelik kural ve sezgi tabanlı sınıflandırıcı.
 * Gönderen paket adı, Türkçe anahtar kelime desenleri, metin sinyalleri ve kullanıcı geri bildirimlerinden
 * öğrenilmiş kişisel kurallara göre kararlar üretir.
 */
class HeuristicClassifier(
    val feedbackLearner: OnlineSenderFeedbackLearner = OnlineSenderFeedbackLearner(),
) {
    private val packageRules =
        mapOf(
            "com.whatsapp" to Kategori.SOSYAL,
            "org.telegram.messenger" to Kategori.SOSYAL,
            "com.instagram.android" to Kategori.SOSYAL,
            "com.twitter.android" to Kategori.SOSYAL,
            "com.facebook.orca" to Kategori.SOSYAL,
            "com.trendyol.app" to Kategori.FIRSAT,
            "com.hepsiburada" to Kategori.FIRSAT,
            "com.getir" to Kategori.FIRSAT,
            "com.amazon.mShop.android.shopping" to Kategori.FIRSAT,
            "android" to Kategori.SISTEM,
            "com.android.systemui" to Kategori.SISTEM,
            "com.google.android.gms" to Kategori.SISTEM,
        )

    private val acilKeywords =
        listOf(
            "doğrulama kodu",
            "onay kodu",
            "giriş kodu",
            "şifreniz",
            "şüpheli işlem",
            "şüpheli",
            "güvenlik uyarısı",
            "izinsiz erişim",
            "izinsiz",
            "kredi kartı harcaması",
            "parola sıfırlama",
            "acil arama",
            "acil",
            "bloke",
        )

    private val firsatKeywords =
        listOf(
            "% indirim",
            "fırsat",
            "kampanya",
            "kupon",
            "kargo bedava",
            "sepette",
            "son gün",
            "kaçırma",
            "özel teklif",
            "son ödeme",
            "fatura son",
            "fatura",
        )

    private val sosyalKeywords =
        listOf(
            "beğendi",
            "yorum yaptı",
            "mesaj gönderdi",
            "takip etmeye başladı",
            "seni etiketledi",
            "gruba ekledi",
            "canlı yayın başladı",
        )

    private val sistemKeywords =
        listOf(
            "güncelleme hazır",
            "yazılım güncellemesi",
            "depolama alanı",
            "pil tasarrufu",
            "sistem güncellemesi",
            "cihaz güvenli",
            "yedekleme tamamlandı",
            "ağa bağlandı",
            "indirme tamamlandı",
            "indirildi",
        )

    private val bultenselKeywords =
        listOf(
            "günlük özet",
            "haftalık bülten",
            "günün haberleri",
            "öne çıkan başlıklar",
            "yeni yazı yayınlandı",
            "bülten",
        )

    suspend fun siniflandir(
        bildirimId: String,
        paketAdi: String,
        baslik: String,
        govde: String,
        baglam: BaglamDurumu = BaglamDurumu.SERBEST,
    ): SiniflandirmaSonucu {
        val mark = TimeSource.Monotonic.markNow()

        // 0. NBT-020: Kullanıcı Geri Bildirimlerinden Öğrenilmiş Kişisel Gönderici Kuralı Kontrolü
        val learnedCategory = feedbackLearner.getLearnedCategory(paketAdi)
        if (learnedCategory != null) {
            return buildResult(
                bildirimId = bildirimId,
                kategori = learnedCategory,
                guvenSkoru = 0.95f,
                gerekce = "Öğrenilmiş gönderici kuralı ($paketAdi -> $learnedCategory)",
                mark = mark,
            )
        }

        val textLower = normalizeText("$baslik $govde")

        // 1. Acil Durum Anahtar Kelimeleri (En yüksek öncelik)
        val matchedAcil = acilKeywords.firstOrNull { textLower.contains(it) }
        if (matchedAcil != null) {
            return buildResult(
                bildirimId = bildirimId,
                kategori = Kategori.ACIL,
                guvenSkoru = 0.95f,
                gerekce = "Acil durum anahtar kelime eşleşmesi: '$matchedAcil'",
                mark = mark,
            )
        }

        // 2. Fırsat Anahtar Kelimeleri
        val matchedFirsat = firsatKeywords.firstOrNull { textLower.contains(it) }
        if (matchedFirsat != null) {
            return buildResult(
                bildirimId = bildirimId,
                kategori = Kategori.FIRSAT,
                guvenSkoru = 0.88f,
                gerekce = "Fırsat/Kampanya anahtar kelime eşleşmesi: '$matchedFirsat'",
                mark = mark,
            )
        }

        // 3. Sosyal Medya Anahtar Kelimeleri
        val matchedSosyal = sosyalKeywords.firstOrNull { textLower.contains(it) }
        if (matchedSosyal != null) {
            return buildResult(
                bildirimId = bildirimId,
                kategori = Kategori.SOSYAL,
                guvenSkoru = 0.90f,
                gerekce = "Sosyal etkileşim anahtar kelime eşleşmesi: '$matchedSosyal'",
                mark = mark,
            )
        }

        // 4. Sistem Anahtar Kelimeleri
        val matchedSistem = sistemKeywords.firstOrNull { textLower.contains(it) }
        if (matchedSistem != null) {
            return buildResult(
                bildirimId = bildirimId,
                kategori = Kategori.SISTEM,
                guvenSkoru = 0.90f,
                gerekce = "Sistem bildirimi anahtar kelime eşleşmesi: '$matchedSistem'",
                mark = mark,
            )
        }

        // 5. Bülten Anahtar Kelimeleri
        val matchedBulten = bultenselKeywords.firstOrNull { textLower.contains(it) }
        if (matchedBulten != null) {
            return buildResult(
                bildirimId = bildirimId,
                kategori = Kategori.BULTENSEL,
                guvenSkoru = 0.85f,
                gerekce = "Bültensel anahtar kelime eşleşmesi: '$matchedBulten'",
                mark = mark,
            )
        }

        // 6. Bilinen Paket Adı Eşleşmesi
        val pkgKategori = packageRules[paketAdi]
        if (pkgKategori != null) {
            return buildResult(
                bildirimId = bildirimId,
                kategori = pkgKategori,
                guvenSkoru = 0.80f,
                gerekce = "Bilinen uygulama paket kategorisi eşleşmesi: '$paketAdi'",
                mark = mark,
            )
        }

        // 7. Belirsiz Bildirim (Düşük Güven Skoru - Katman 2 LLM'e devredilebilir)
        return buildResult(
            bildirimId = bildirimId,
            kategori = Kategori.BULTENSEL,
            guvenSkoru = 0.50f,
            gerekce = "Belirsiz bildirim, sezgisel kural eşleşmesi bulunamadı",
            mark = mark,
        )
    }

    private fun normalizeText(text: String): String =
        text
            .replace('İ', 'i')
            .replace('I', 'ı')
            .lowercase()

    private fun buildResult(
        bildirimId: String,
        kategori: Kategori,
        guvenSkoru: Float,
        gerekce: String,
        mark: TimeSource.Monotonic.ValueTimeMark,
    ): SiniflandirmaSonucu {
        val durationMs = mark.elapsedNow().inWholeMilliseconds
        return SiniflandirmaSonucu(
            bildirimId = bildirimId,
            kategori = kategori,
            guvenSkoru = guvenSkoru,
            gerekce = gerekce,
            hangiKatman = SiniflandirmaKatmani.HEURISTIC,
            islemSuresiMs = durationMs,
        )
    }
}

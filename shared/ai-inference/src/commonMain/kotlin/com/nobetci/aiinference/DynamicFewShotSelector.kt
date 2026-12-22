package com.nobetci.aiinference

import com.nobetci.domain.Kategori

/**
 * Gemma 3 270M Cihaz-İçi Dinamik & Statik Few-Shot Örnek Seçici (NBT-LORA-005).
 */
object DynamicFewShotSelector {
    // Her kategoriden 1-2 yüksek kaliteli varsayılan statik tohum örnekleri
    val STATIK_TOHUM_ORNEKLER =
        listOf(
            FewShotOrnek(
                paketAdi = "com.banka.cepsubesi",
                baslik = "Tek Kullanımlık Şifre (OTP)",
                govde = "Giriş yapabilmeniz için tek kullanım şifreniz: 948201. Kimseyle paylaşmayın.",
                kategori = Kategori.ACIL,
                gerekce = "Zaman duyarlı OTP güvenlik kodu.",
            ),
            FewShotOrnek(
                paketAdi = "com.trendyol.app",
                baslik = "Sepetinizde %50 İndirim Fırsatı!",
                govde = "Sepetinizdeki ürünlerde dev fırsat başladı. Tamamlamak için hemen tıkla.",
                kategori = Kategori.FIRSAT,
                gerekce = "Promosyonel e-ticaret indirim teklifi.",
            ),
            FewShotOrnek(
                paketAdi = "com.google.android.gm",
                baslik = "Haftalık Teknoloji Bülteni",
                govde = "Yapay zeka ve mobil mimari dünyasında bu haftanın öne çıkan gelişmeleri.",
                kategori = Kategori.BULTENSEL,
                gerekce = "Periyodik bilgilendirici e-posta bülteni.",
            ),
            FewShotOrnek(
                paketAdi = "com.whatsapp",
                baslik = "Ahmet size bir mesaj gönderdi",
                govde = "Selam, yarınki proje toplantısı saat 14:00'te mi yapılacaktı?",
                kategori = Kategori.SOSYAL,
                gerekce = "Kişisel direkt sohbet mesajı.",
            ),
            FewShotOrnek(
                paketAdi = "android",
                baslik = "Yedekleme Tamamlandı",
                govde = "Uygulama verileriniz Google Drive üzerine başarıyla yedeklendi.",
                kategori = Kategori.SISTEM,
                gerekce = "Rutin cihaz arka plan durum bildirimi.",
            ),
        )

    /**
     * Kullanıcı geçmiş düzeltmelerini ve statik tohum örnekleri harmanlayarak
     * hedef token sınırını aşmayacak en alakalı Few-Shot örneklerini seçer.
     */
    fun selectExamples(
        baslik: String,
        govde: String,
        paketAdi: String? = null,
        kullaniciGeriBildirimleri: List<FewShotOrnek> = emptyList(),
        limit: Int = 4,
    ): List<FewShotOrnek> {
        val selected = mutableListOf<FewShotOrnek>()
        val textLower = "$baslik $govde".lowercase()

        // 1. Önce kullanıcının aynı uygulama veya aynı anahtar kelimedeki düzeltmelerini ekle
        if (kullaniciGeriBildirimleri.isNotEmpty()) {
            val matchingUserCorrections =
                kullaniciGeriBildirimleri.filter { userEx ->
                    (paketAdi != null && userEx.paketAdi == paketAdi) ||
                        textLower.contains(userEx.baslik.lowercase()) ||
                        textLower.contains(userEx.govde.lowercase())
                }.take(limit)

            selected.addAll(matchingUserCorrections)
        }

        // 2. Eksik kalan slotları Statik Tohum Örnekler ile tamamla (Dengeli Kategori Dağılımı)
        if (selected.size < limit) {
            val neededCount = limit - selected.size
            val usedCategories = selected.map { it.kategori }.toSet()

            val fallbackCandidates =
                STATIK_TOHUM_ORNEKLER
                    .filter { it.kategori !in usedCategories }
                    .take(neededCount)

            selected.addAll(fallbackCandidates)
        }

        return selected.take(limit)
    }
}

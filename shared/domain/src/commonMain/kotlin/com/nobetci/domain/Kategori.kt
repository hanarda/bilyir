package com.nobetci.domain

import kotlinx.serialization.Serializable

/**
 * Bildirim sınıflandırma kategorileri.
 */
@Serializable
enum class Kategori {
    /** Anında müdahale veya dikkat gerektiren kritik bildirimler (Örn: Banka şüpheli işlem, VIP kişiden arama) */
    ACIL,

    /** Zaman hassasiyeti olan ve fayda sağlayan fırsatlar (Örn: Fatura son ödeme, kargo teslimat) */
    FIRSAT,

    /** Bültensel, bilgilendirme amaçlı toplu bildirimler (Örn: Günlük haber özeti, sistem durumu) */
    BULTENSEL,

    /** Sosyal medya, grup sohbetleri ve eğlence bildirimleri */
    SOSYAL,

    /** Sistem bildirimleri, uygulama güncellemeleri ve teknik durumlar */
    SISTEM,
}

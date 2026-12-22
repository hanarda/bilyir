package com.nobetci.domain

import kotlinx.serialization.Serializable

/**
 * Bir bildirimin sınıflandırma motoru tarafından üretilen sonucu.
 */
@Serializable
data class SiniflandirmaSonucu(
    /** İlgili BildirimOlayi kimliği */
    val bildirimId: String,
    /** Atanan sınıflandırma kategorisi */
    val kategori: Kategori,
    /** Sınıflandırma güven skoru (0.0f - 1.0f) */
    val guvenSkoru: Float,
    /** Kararın gerekçesi (Örn: "VIP kişi eşleşmesi", "Finansal kelime heuristiği") */
    val gerekce: String,
    /** Kararın üretildiği katman */
    val hangiKatman: SiniflandirmaKatmani,
    /** İşlemin kaç ms sürdüğü */
    val islemSuresiMs: Long,
)

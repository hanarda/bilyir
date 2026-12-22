package com.nobetci.domain

import kotlinx.serialization.Serializable

/**
 * Bağlamsal durum hesaplamasında kullanılan takvim etkinliği verisi.
 */
@Serializable
data class TakvimEtkinlik(
    val id: String,
    val baslik: String,
    val baslangicZamani: Long,
    val bitisZamani: Long,
    val toplantiMi: Boolean = true,
)

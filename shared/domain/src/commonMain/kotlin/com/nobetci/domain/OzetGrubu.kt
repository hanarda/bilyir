package com.nobetci.domain

import kotlinx.serialization.Serializable

/**
 * Belirli bir kaynak uygulamaya göre gruplanmış bildirim kümesi.
 */
@Serializable
data class OzetGrubu(
    val paketAdi: String,
    val grupBasligi: String,
    val bildirimler: List<OzetOgesi>,
    val enSonZamanDamgasi: Long,
) {
    val toplamSayi: Int get() = bildirimler.size
}

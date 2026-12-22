package com.nobetci.domain

import kotlinx.serialization.Serializable

/**
 * Kullanıcıya sunulacak veya WorkManager / LLM ile özetlenecek tam günlük/periyodik bülten paketi.
 */
@Serializable
data class OzetBulteni(
    val bultenId: String,
    val olusturulmaZamani: Long,
    val gruplar: List<OzetGrubu>,
) {
    val toplamBildirimSayisi: Int get() = gruplar.sumOf { it.toplamSayi }
}

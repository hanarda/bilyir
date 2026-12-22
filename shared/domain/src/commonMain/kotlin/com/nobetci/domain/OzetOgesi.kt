package com.nobetci.domain

import kotlinx.serialization.Serializable

/**
 * Özet bültenindeki tekil bir bildirim öğesi.
 */
@Serializable
data class OzetOgesi(
    val bildirimId: String,
    val paketAdi: String,
    val baslik: String,
    val govde: String,
    val zamanDamgasi: Long,
    val deepLinkUri: String? = null,
)

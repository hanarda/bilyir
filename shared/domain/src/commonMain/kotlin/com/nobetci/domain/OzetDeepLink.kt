package com.nobetci.domain

import kotlinx.serialization.Serializable

/**
 * NBT-029: Özet bildirimi ve aksiyon butonları için Deep Link veri yapısı.
 */
@Serializable
data class OzetDeepLink(
    val rawUri: String,
    val hedef: DeepLinkHedef,
    val bultenId: String? = null,
    val paketAdi: String? = null,
    val bildirimId: String? = null,
)

enum class DeepLinkHedef {
    BULTEN_DETAY,
    UYGULAMA_LISTESI,
    BILDIRIM_DETAY,
    VARSAYILAN,
}

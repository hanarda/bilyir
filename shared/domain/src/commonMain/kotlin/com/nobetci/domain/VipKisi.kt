package com.nobetci.domain

import kotlinx.serialization.Serializable

/**
 * VIP varlık türü (Kişi veya Uygulama).
 */
@Serializable
enum class VipTip {
    /** Kişi / rehber kaydı */
    KISI,

    /** Uygulama paket adı (Örn: banka uygulaması) */
    UYGULAMA,
}

/**
 * Kullanıcı tarafından tanımlanan VIP kişi veya uygulama.
 * VIP bildirimleri doğrudan ACIL kategorisine girer veya sessize alınmaz.
 */
@Serializable
data class VipKisi(
    /** VIP kaydı kimliği */
    val id: String,
    /** Görüntüleme adı (Örn: "Anne", "Garanti BBVA") */
    val ad: String,
    /** Uygulama paket adı veya rehber kişi hash'i */
    val paketAdiVeyaIdentifier: String,
    /** VIP tipi (Kişi veya Uygulama) */
    val tip: VipTip,
    /** Eklendiği zaman (epoch ms) */
    val eklendigiZaman: Long,
    /** Kuralın aktif olup olmadığı */
    val aktifMi: Boolean = true,
)

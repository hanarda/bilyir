package com.nobetci.domain

import kotlinx.serialization.Serializable

/**
 * NBT-027 / NBT-029: Şablon ve LLM hibrit özet çıktısı.
 * Halüsinasyon Kontrolü & Deep Link Entegrasyonu.
 */
@Serializable
data class HibritOzetSonucu(
    val bultenId: String,
    val sablonBaslik: String,
    val toplamUygulamaSayisi: Int,
    val toplamBildirimSayisi: Int,
    val grupOzetleri: List<GrupOzetDetayi>,
    val tamMetin: String,
    val llmKullanildiMi: Boolean,
    val bultenDeepLinkUri: String = DeepLinkGenerator.buildBultenDeepLink(bultenId),
)

@Serializable
data class GrupOzetDetayi(
    val paketAdi: String,
    val grupBasligi: String,
    val bildirimSayisi: Int,
    val anlatiMetni: String,
    val deepLinkUri: String = DeepLinkGenerator.buildAppDeepLink(paketAdi),
)

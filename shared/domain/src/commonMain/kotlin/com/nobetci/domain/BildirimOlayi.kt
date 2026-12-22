package com.nobetci.domain

import kotlinx.serialization.Serializable

/**
 * Cihaza gelen bir bildirimin işlenmiş temsilcisi.
 * Cihaz içi görünürlük için başlık ve gövde bilgileri barındırılabilir.
 */
@Serializable
data class BildirimOlayi(
    /** Benzersiz bildirim olayı kimliği */
    val id: String,
    /** Gönderen uygulamanın paket adı (Örn: com.whatsapp) */
    val paketAdi: String,
    /** Bildirim başlığının SHA-256 hash değeri */
    val baslikHash: String,
    /** Bildirim gövdesinin SHA-256 hash değeri */
    val govdeHash: String,
    /** Bildirim metninin karakter uzunluğu */
    val metinUzunlugu: Int,
    /** Bildirimin oluşturulma / alınma zamanı (epoch ms) */
    val zamanDamgasi: Long,
    /** Android/iOS yerel bildirim kategorisi (varsa, Örn: "msg", "alarm") */
    val yerelKategori: String? = null,
    /** Bildirimin öncelik / önem seviyesi (-2 ile 2 arası) */
    val oncelikSeviyesi: Int = 0,
    /** Gönderen kişinin/hesabın hash değeri (varsa) */
    val gonderenHash: String? = null,
    /** Bildirim başlığı / Gönderen kişi (Örn: "Ahmet Yılmaz", "Trendyol") */
    val baslik: String? = null,
    /** Bildirim metin içeriği (Örn: "Yarın toplantı saat 14:00'te") */
    val govde: String? = null,
    /** Ek yapısal meta veriler (kanal ID, grup anahtarı vb.) */
    val ekMetaVeri: Map<String, String> = emptyMap(),
)

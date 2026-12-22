package com.nobetci.domain

import kotlinx.serialization.Serializable

/**
 * Katman 1 acil durum kuralı.
 * Belirtilen anahtar kelimelerden biri bildirimde (hash/arama öncesi) geçerse doğrudan ACIL tetiklenir.
 */
@Serializable
data class AcilDurumKurali(
    /** Kural kimliği */
    val id: String,
    /** Kural adı (Örn: "Şüpheli İşlem Alarmı", "Hastane Bildirimleri") */
    val kuralAdi: String,
    /** Tetikleyici anahtar kelimeler (Örn: ["şüpheli", "kodunuz", "doğrulama", "alarm"]) */
    val anahtarKelimeler: List<String>,
    /** Kuralın geçerli olduğu paket adları (Boş liste = Tüm uygulamalar) */
    val hedefPaketler: List<String> = emptyList(),
    /** Kuralın aktiflik durumu */
    val aktifMi: Boolean = true,
    /** Oluşturulma zamanı (epoch ms) */
    val olusturulmaZamani: Long,
)

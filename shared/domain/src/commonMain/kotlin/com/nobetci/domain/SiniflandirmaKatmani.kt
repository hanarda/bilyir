package com.nobetci.domain

import kotlinx.serialization.Serializable

/**
 * Bildirimin hangi sınıflandırma katmanında işlendiğini belirten enum.
 */
@Serializable
enum class SiniflandirmaKatmani {
    /** Katman 1: VIP listesi ve Acil durum kuralları (En hızlı, 0ms latency) */
    VIP_ACIL_KURALI,

    /** Katman 2: Kural tabanlı Heuristic motoru (~1-2ms) */
    HEURISTIC,

    /** Katman 3: Cihaz içi LLM / AI çıkarım motoru (~50-200ms) */
    LLM_ON_DEVICE,

    /** Kullanıcının el ile geçmişte verdiği geri bildirim eşleşmesi */
    KULLANICI_TERCIHI,
}

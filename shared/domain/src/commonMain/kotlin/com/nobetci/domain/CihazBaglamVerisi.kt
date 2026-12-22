package com.nobetci.domain

import kotlinx.serialization.Serializable

/**
 * Bağlam motorunun BaglamDurumu hesaplaması için topladığı cihaz anlık verileri.
 */
@Serializable
data class CihazBaglamVerisi(
    val dndAktifMi: Boolean = false,
    val surusTespitEdildiMi: Boolean = false,
    val hizKmh: Float = 0.0f,
    val onPlanPaketAdi: String? = null,
    val takvimEtkinlikleri: List<TakvimEtkinlik> = emptyList(),
)

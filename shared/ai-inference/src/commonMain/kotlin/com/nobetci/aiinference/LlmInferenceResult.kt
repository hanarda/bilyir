package com.nobetci.aiinference

import com.nobetci.domain.Kategori
import kotlinx.serialization.Serializable

/**
 * Yerel LLM çıkarım sonucunun ayrıştırılmış ve filtrelenmiş verisi.
 */
@Serializable
data class LlmInferenceResult(
    val kategori: Kategori,
    val guvenSkoru: Float,
    val gerekce: String,
    val ozet: String,
)

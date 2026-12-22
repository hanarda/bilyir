package com.nobetci.aiinference

import com.nobetci.domain.Kategori
import kotlinx.serialization.Serializable

/**
 * Gemma 3 270M Cihaz-İçi Few-Shot Prompt Örneği.
 */
@Serializable
data class FewShotOrnek(
    val paketAdi: String? = null,
    val baslik: String,
    val govde: String,
    val kategori: Kategori,
    val gerekce: String? = null,
    val isKullaniciDuzeltmesi: Boolean = false,
)

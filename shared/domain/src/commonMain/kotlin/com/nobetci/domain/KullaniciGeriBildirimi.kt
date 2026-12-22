package com.nobetci.domain

import kotlinx.serialization.Serializable

/**
 * Kullanıcının yanlış yapılan bir sınıflandırmayı düzeltmek için verdiği geri bildirim.
 * Yerel öğrenme algoritmalarında ağırlıkları güncellemek için kullanılır.
 */
@Serializable
data class KullaniciGeriBildirimi(
    /** Geri bildirim kaydı kimliği */
    val id: String,
    /** İlgili bildirim kimliği */
    val bildirimId: String,
    /** Otomatik atanan orijinal kategori */
    val orijinalKategori: Kategori,
    /** Kullanıcının düzelttiği doğru kategori */
    val duzeltilenKategori: Kategori,
    /** Geri bildirimin verildiği zaman (epoch ms) */
    val zamanDamgasi: Long,
    /** Kullanıcının eklediği opsiyonel not */
    val not: String? = null,
)

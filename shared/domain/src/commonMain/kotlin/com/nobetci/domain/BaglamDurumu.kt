package com.nobetci.domain

import kotlinx.serialization.Serializable

/**
 * Kullanıcının mevcut bağlamsal durumu.
 * Bildirim erteleme ve filtreleme kararlarında kullanılır.
 */
@Serializable
enum class BaglamDurumu {
    /** Kullanıcı odaklanma/çalışma modunda */
    ODAKLANMIS,

    /** Kullanıcı sürüş halinde */
    SURUS,

    /** Kullanıcı takvim toplantısında */
    TOPLANTI,

    /** Kullanıcı serbest zaman modunda */
    SERBEST,
}

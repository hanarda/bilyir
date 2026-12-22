package com.nobetci.domain

/**
 * NBT-028: Özet bildirimlerinin arka planda zamanlanması için platform bağımsız arayüz (Android WorkManager / iOS BGTaskScheduler).
 */
interface OzetZamanlayici {
    /**
     * Özet bülteninin belirtilen saat aralığında periyodik olarak çalışmasını zamanlar.
     * @param saatAraligi Kaç saatte bir çalışacağı (varsayılan: 4 saat)
     */
    fun ozetZamanla(saatAraligi: Int = 4)

    /**
     * Aktif özet bülten zamanlamasını iptal eder.
     */
    fun ozetZamanlamasiniIptalEt()

    /**
     * Özet zamanlamasının aktif olup olmadığını kontrol eder.
     */
    fun ozetZamanlamasiAktifMi(): Boolean
}

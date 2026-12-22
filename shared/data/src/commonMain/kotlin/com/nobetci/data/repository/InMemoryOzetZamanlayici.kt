package com.nobetci.data.repository

import com.nobetci.domain.OzetZamanlayici

/**
 * Testler ve KMP ortak katmanı için bellek-içi (InMemory) OzetZamanlayici implementasyonu.
 */
class InMemoryOzetZamanlayici : OzetZamanlayici {

    private var aktifMi: Boolean = false
    private var sonZamanlananAralikSaat: Int = 0

    override fun ozetZamanla(saatAraligi: Int) {
        aktifMi = true
        sonZamanlananAralikSaat = saatAraligi
    }

    override fun ozetZamanlamasiniIptalEt() {
        aktifMi = false
        sonZamanlananAralikSaat = 0
    }

    override fun ozetZamanlamasiAktifMi(): Boolean {
        return aktifMi
    }

    fun getSonZamanlananAralikSaat(): Int = sonZamanlananAralikSaat
}

package com.nobetci.data

import com.nobetci.data.repository.InMemoryOzetZamanlayici
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OzetZamanlayiciTest {

    @Test
    fun testScheduleAndCancelPeriodicSummary() {
        val zamanlayici = InMemoryOzetZamanlayici()

        assertFalse(zamanlayici.ozetZamanlamasiAktifMi())
        assertEquals(0, zamanlayici.getSonZamanlananAralikSaat())

        zamanlayici.ozetZamanla(4)

        assertTrue(zamanlayici.ozetZamanlamasiAktifMi())
        assertEquals(4, zamanlayici.getSonZamanlananAralikSaat())

        zamanlayici.ozetZamanlamasiniIptalEt()

        assertFalse(zamanlayici.ozetZamanlamasiAktifMi())
        assertEquals(0, zamanlayici.getSonZamanlananAralikSaat())
    }
}

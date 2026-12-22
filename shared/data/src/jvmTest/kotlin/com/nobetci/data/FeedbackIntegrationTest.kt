package com.nobetci.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.nobetci.data.db.NobetciDatabase
import com.nobetci.data.repository.InMemoryGeriBildirimRepository
import com.nobetci.data.repository.SqlDelightGeriBildirimRepository
import com.nobetci.domain.Kategori
import com.nobetci.domain.KullaniciGeriBildirimi
import com.nobetci.domain.repository.GeriBildirimRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class FeedbackIntegrationTest {
    private lateinit var database: NobetciDatabase

    @BeforeTest
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        NobetciDatabase.Schema.create(driver)
        database = NobetciDatabase(driver)
    }

    private fun getRepositories(): List<GeriBildirimRepository> =
        listOf(
            InMemoryGeriBildirimRepository(),
            SqlDelightGeriBildirimRepository(database),
        )

    @Test
    fun testThumbsUpFeedback_SavesSameCategoryToDatabase() =
        runBlocking {
            getRepositories().forEach { repo ->
                val feedback =
                    KullaniciGeriBildirimi(
                        id = "gb-thumbs-up-1",
                        bildirimId = "notif-100",
                        orijinalKategori = Kategori.ACIL,
                        duzeltilenKategori = Kategori.ACIL,
                        zamanDamgasi = 1700000000000L,
                        not = null,
                    )

                repo.geriBildirimKaydet(feedback)

                val savedList = repo.tumGeriBildirimleriGetir()
                assertEquals(1, savedList.size)

                val savedEntry = savedList.firstOrNull { it.id == "gb-thumbs-up-1" }
                assertNotNull(savedEntry)
                assertEquals(Kategori.ACIL, savedEntry.orijinalKategori)
                assertEquals(Kategori.ACIL, savedEntry.duzeltilenKategori)

                repo.tumGeriBildirimleriSil()
            }
        }

    @Test
    fun testCorrectionFeedback_SavesCorrectedCategoryToDatabase() =
        runBlocking {
            getRepositories().forEach { repo ->
                val correctionFeedback =
                    KullaniciGeriBildirimi(
                        id = "gb-fix-1",
                        bildirimId = "notif-101",
                        orijinalKategori = Kategori.BULTENSEL,
                        duzeltilenKategori = Kategori.FIRSAT,
                        zamanDamgasi = 1700000005000L,
                        not = "Bu bir kampanya bildirimidir, bülten değil.",
                    )

                repo.geriBildirimKaydet(correctionFeedback)

                val savedList = repo.tumGeriBildirimleriGetir()
                assertEquals(1, savedList.size)

                val savedEntry = savedList.firstOrNull { it.id == "gb-fix-1" }
                assertNotNull(savedEntry)
                assertEquals(Kategori.BULTENSEL, savedEntry.orijinalKategori)
                assertEquals(Kategori.FIRSAT, savedEntry.duzeltilenKategori)
                assertEquals("Bu bir kampanya bildirimidir, bülten değil.", savedEntry.not)

                repo.tumGeriBildirimleriSil()
            }
        }

    @Test
    fun testFlowObservation_EmitsNewFeedbackOnSave() =
        runBlocking {
            getRepositories().forEach { repo ->
                val feedback =
                    KullaniciGeriBildirimi(
                        id = "gb-flow-1",
                        bildirimId = "notif-102",
                        orijinalKategori = Kategori.SOSYAL,
                        duzeltilenKategori = Kategori.SISTEM,
                        zamanDamgasi = 1700000010000L,
                    )

                repo.geriBildirimKaydet(feedback)

                val emittedList = repo.tumGeriBildirimleriGozlemle().first()
                assertTrue(emittedList.any { it.id == "gb-flow-1" })

                repo.tumGeriBildirimleriSil()
            }
        }
}

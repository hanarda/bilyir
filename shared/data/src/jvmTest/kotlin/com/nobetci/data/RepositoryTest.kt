package com.nobetci.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.nobetci.data.db.NobetciDatabase
import com.nobetci.data.repository.InMemoryBildirimRepository
import com.nobetci.data.repository.InMemoryGeriBildirimRepository
import com.nobetci.data.repository.InMemoryKuralRepository
import com.nobetci.data.repository.InMemoryVipRepository
import com.nobetci.data.repository.SqlDelightBildirimRepository
import com.nobetci.data.repository.SqlDelightGeriBildirimRepository
import com.nobetci.data.repository.SqlDelightKuralRepository
import com.nobetci.data.repository.SqlDelightVipRepository
import com.nobetci.domain.AcilDurumKurali
import com.nobetci.domain.BildirimOlayi
import com.nobetci.domain.Kategori
import com.nobetci.domain.KullaniciGeriBildirimi
import com.nobetci.domain.SiniflandirmaKatmani
import com.nobetci.domain.SiniflandirmaSonucu
import com.nobetci.domain.VipKisi
import com.nobetci.domain.VipTip
import com.nobetci.domain.repository.BildirimRepository
import com.nobetci.domain.repository.GeriBildirimRepository
import com.nobetci.domain.repository.KuralRepository
import com.nobetci.domain.repository.VipRepository
import kotlinx.coroutines.runBlocking
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RepositoryTest {
    private lateinit var database: NobetciDatabase

    @BeforeTest
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        NobetciDatabase.Schema.create(driver)
        database = NobetciDatabase(driver)
    }

    @Test
    fun testBildirimRepositories() =
        runBlocking {
            val repositories =
                listOf<BildirimRepository>(
                    InMemoryBildirimRepository(),
                    SqlDelightBildirimRepository(database),
                )

            repositories.forEach { repo ->
                val olay =
                    BildirimOlayi(
                        id = "evt-100",
                        paketAdi = "com.banka.app",
                        baslikHash = "hash1",
                        govdeHash = "hash2",
                        metinUzunlugu = 30,
                        zamanDamgasi = 1700000000000L,
                    )
                val sonuc =
                    SiniflandirmaSonucu(
                        bildirimId = "evt-100",
                        kategori = Kategori.ACIL,
                        guvenSkoru = 0.99f,
                        gerekce = "Banka Uyarısı",
                        hangiKatman = SiniflandirmaKatmani.VIP_ACIL_KURALI,
                        islemSuresiMs = 1L,
                    )

                // Insert
                repo.bildirimKaydet(olay, sonuc)

                // Select
                val list = repo.tumBildirimleriGetir()
                assertEquals(1, list.size)
                assertEquals("evt-100", list[0].first.id)
                assertEquals(Kategori.ACIL, list[0].second.kategori)

                // Select by ID
                val byId = repo.bildirimGetirById("evt-100")
                assertNotNull(byId)
                assertEquals("com.banka.app", byId.first.paketAdi)

                // Select by Kategori
                val acilList = repo.kategoriyeGoreGetir(Kategori.ACIL)
                assertEquals(1, acilList.size)

                val sosyalList = repo.kategoriyeGoreGetir(Kategori.SOSYAL)
                assertTrue(sosyalList.isEmpty())

                // Delete
                repo.bildirimSil("evt-100")
                assertNull(repo.bildirimGetirById("evt-100"))

                repo.tumBildirimleriSil()
            }
        }

    @Test
    fun testVipRepositories() =
        runBlocking {
            val repositories =
                listOf<VipRepository>(
                    InMemoryVipRepository(),
                    SqlDelightVipRepository(database),
                )

            repositories.forEach { repo ->
                val vip =
                    VipKisi(
                        id = "vip-100",
                        ad = "Doktor",
                        paketAdiVeyaIdentifier = "com.whatsapp",
                        tip = VipTip.KISI,
                        eklendigiZaman = 1700000000000L,
                        aktifMi = true,
                    )

                repo.vipEkle(vip)

                assertTrue(repo.isVip("com.whatsapp"))
                assertEquals(1, repo.aktifVipKisileriGetir().size)

                // Deactivate
                repo.vipDurumGuncelle("vip-100", false)
                assertFalse(repo.isVip("com.whatsapp"))
                assertTrue(repo.aktifVipKisileriGetir().isEmpty())

                // Delete
                repo.vipSil("vip-100")
                assertTrue(repo.tumVipKisileriGetir().isEmpty())
            }
        }

    @Test
    fun testKuralRepositories() =
        runBlocking {
            val repositories =
                listOf<KuralRepository>(
                    InMemoryKuralRepository(),
                    SqlDelightKuralRepository(database),
                )

            repositories.forEach { repo ->
                val kural =
                    AcilDurumKurali(
                        id = "kural-100",
                        kuralAdi = "Kod Doğrulama",
                        anahtarKelimeler = listOf("kod", "şifre"),
                        aktifMi = true,
                        olusturulmaZamani = 1700000000000L,
                    )

                repo.kuralEkle(kural)

                val active = repo.aktifKurallariGetir()
                assertEquals(1, active.size)
                assertEquals("Kod Doğrulama", active[0].kuralAdi)

                repo.kuralDurumGuncelle("kural-100", false)
                assertTrue(repo.aktifKurallariGetir().isEmpty())

                repo.kuralSil("kural-100")
                assertTrue(repo.tumKurallariGetir().isEmpty())
            }
        }

    @Test
    fun testGeriBildirimRepositories() =
        runBlocking {
            val repositories =
                listOf<GeriBildirimRepository>(
                    InMemoryGeriBildirimRepository(),
                    SqlDelightGeriBildirimRepository(database),
                )

            repositories.forEach { repo ->
                val gb =
                    KullaniciGeriBildirimi(
                        id = "gb-100",
                        bildirimId = "evt-100",
                        orijinalKategori = Kategori.BULTENSEL,
                        duzeltilenKategori = Kategori.FIRSAT,
                        zamanDamgasi = 1700000000000L,
                    )

                repo.geriBildirimKaydet(gb)
                assertEquals(1, repo.tumGeriBildirimleriGetir().size)

                repo.tumGeriBildirimleriSil()
                assertTrue(repo.tumGeriBildirimleriGetir().isEmpty())
            }
        }
}

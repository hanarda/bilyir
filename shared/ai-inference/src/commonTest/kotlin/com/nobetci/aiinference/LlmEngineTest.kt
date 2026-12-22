package com.nobetci.aiinference

import com.nobetci.domain.BaglamDurumu
import com.nobetci.domain.Kategori
import com.nobetci.domain.SiniflandirmaKatmani
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class LlmEngineTest {
    private val llmEngine = LlmEngine(LlmEngineConfig(isMockMode = true))

    @Test
    fun testSiniflandir_AcilBildirim_ReturnsKatman3Result() =
        runTest {
            val sonuc =
                llmEngine.siniflandir(
                    bildirimId = "test-123",
                    baslik = "SMS Doğrulama Kodu",
                    govde = "Giriş yapmak için şifreniz: 49281. Kimseyle paylaşmayın.",
                    baglam = BaglamDurumu.SERBEST,
                )

            assertEquals("test-123", sonuc.bildirimId)
            assertEquals(Kategori.ACIL, sonuc.kategori)
            assertEquals(SiniflandirmaKatmani.LLM_ON_DEVICE, sonuc.hangiKatman)
            assertTrue(sonuc.guvenSkoru >= 0.80f)
            assertNotNull(sonuc.gerekce)
        }

    @Test
    fun testInfer_FirsatBildirim_ReturnsLlmInferenceResult() =
        runTest {
            val result =
                llmEngine.infer(
                    baslik = "Son Dakika İndirim Fırsatı",
                    govde = "%50 indirimli ürünleri kaçırmayın!",
                )

            assertEquals(Kategori.FIRSAT, result.kategori)
            assertTrue(result.guvenSkoru >= 0.80f)
            assertTrue(result.ozet.isNotEmpty())
        }

    @Test
    fun testPromptFormatter_FormatPrompt_WithFewShotExamples_ContainsRequiredStructure() {
        val fewShotOrnekler =
            listOf(
                FewShotOrnek(
                    paketAdi = "com.trendyol.app",
                    baslik = "Kuponunuz tanımlandı",
                    govde = "50 TL hediye kupon",
                    kategori = Kategori.FIRSAT,
                    gerekce = "Promosyon teklifi",
                ),
            )

        val prompt =
            LlmPromptFormatter.formatPrompt(
                baslik = "Test Başlık",
                govde = "Test Gövde",
                paketAdi = "com.test.app",
                fewShotOrnekler = fewShotOrnekler,
            )

        assertTrue(prompt.contains("Sen Nöbetçi bildirim sınıflandırıcısısın"))
        assertTrue(prompt.contains("HIZLI ÖRNEKLER (FEW-SHOT)"))
        assertTrue(prompt.contains("Paket: com.trendyol.app"))
        assertTrue(prompt.contains("ANALİZ EDİLECEK BİLDİRİM"))
        assertTrue(prompt.contains("Paket: com.test.app"))
    }

    @Test
    fun testDynamicFewShotSelector_SelectsUserCorrectionsAndStaticSeed() {
        val userCorrections =
            listOf(
                FewShotOrnek(
                    paketAdi = "com.özel.app",
                    baslik = "Kişisel Özel Bildirim",
                    govde = "Benim düzeltmem",
                    kategori = Kategori.SOSYAL,
                    isKullaniciDuzeltmesi = true,
                ),
            )

        val selected =
            DynamicFewShotSelector.selectExamples(
                baslik = "Kişisel Özel Bildirim",
                govde = "Test",
                paketAdi = "com.özel.app",
                kullaniciGeriBildirimleri = userCorrections,
                limit = 4,
            )

        assertEquals(4, selected.size)
        assertTrue(selected.first().isKullaniciDuzeltmesi)
        assertEquals("com.özel.app", selected.first().paketAdi)
    }

    @Test
    fun testPromptFormatter_ParseResponse_ValidJson_ReturnsParsedResult() {
        val rawJson =
            """
            {
              "kategori": "FIRSAT",
              "guvenSkoru": 0.91,
              "gerekce": "Büyük indirim duyurusu",
              "ozet": "İndirim Fırsatı"
            }
            """.trimIndent()

        val parsed = LlmPromptFormatter.parseResponse(rawJson, defaultBaslik = "Varsayılan")

        assertEquals(Kategori.FIRSAT, parsed.kategori)
        assertEquals(0.91f, parsed.guvenSkoru)
        assertEquals("Büyük indirim duyurusu", parsed.gerekce)
    }
}

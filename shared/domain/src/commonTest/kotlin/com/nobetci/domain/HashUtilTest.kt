package com.nobetci.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class HashUtilTest {
    @Test
    fun testSha256StandardVectors() {
        // Standart NIST SHA-256 test vektörleri
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            HashUtil.sha256(""),
        )

        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            HashUtil.sha256("abc"),
        )

        assertEquals(
            "b94d27b9934d3e08a52e52d7da7dabfac484efe37a5380ee9088f7ace2efcde9",
            HashUtil.sha256("hello world"),
        )
    }

    @Test
    fun testNormalizeTurkishCharacters() {
        // Türkçe özel harflerin doğru küçük harfe çevrildiğini doğrula
        val input = "ŞÜPHELİ İŞLEM Işık ĞÖÇ"
        val expected = "şüpheli işlem ışık ğöç"
        assertEquals(expected, HashUtil.normalizeTurkish(input))

        // Büyük 'I' -> küçük 'ı' ve Büyük 'İ' -> küçük 'i' kontrolü
        assertEquals("ışık", HashUtil.normalizeTurkish("IŞIK"))
        assertEquals("istanbul", HashUtil.normalizeTurkish("İSTANBUL"))
    }

    @Test
    fun testSanitizeText() {
        // Fazla boşluklar, tab/newline temizleme
        val messyText = "  ŞÜPHELİ   İŞLEM  \n\t Alarmı  "
        val expected = "şüpheli işlem alarmı"
        assertEquals(expected, HashUtil.sanitizeText(messyText))
    }

    @Test
    fun testHashNotificationContentDeterministic() {
        // Aynı metin farklı boşluk varyasyonlarıyla aynı hash'i üretmeli
        val text1 = "Garanti BBVA: Hesabınızdan 500 TL çekildi."
        val text2 = "  GARANTİ BBVA:   Hesabınızdan 500  TL çekildi. \n"

        val hash1 = HashUtil.hashNotificationContent(text1)
        val hash2 = HashUtil.hashNotificationContent(text2)

        assertEquals(64, hash1.length)
        assertEquals(hash1, hash2)
    }

    @Test
    fun testHashNotificationContentDifferentForDifferentTexts() {
        val hash1 = HashUtil.hashNotificationContent("Garanti BBVA 500 TL")
        val hash2 = HashUtil.hashNotificationContent("Garanti BBVA 1000 TL")

        assertNotEquals(hash1, hash2)
    }
}

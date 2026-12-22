package com.nobetci.rulesengine

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EmergencyMatcherTest {

    @Test
    fun testTier1EmergencyPositiveCases() {
        assertTrue(EmergencyMatcher.isTier1Emergency("Kaza geçirdim", "Hemen ambulans çağır"))
        assertTrue(EmergencyMatcher.isTier1Emergency("Acil", "Hastaneye kaldırıldım"))
        assertTrue(EmergencyMatcher.isTier1Emergency("Güvenlik İkazı", "Biri kapıyı zorluyor polisi ara"))
        assertTrue(EmergencyMatcher.isTier1Emergency("Banka İkazı", "Hesabınızda şüpheli işlem tespit edildi"))
        assertTrue(EmergencyMatcher.isTier1Emergency("Yangın", "Evde yangın var yardım edin"))
        assertTrue(EmergencyMatcher.isTier1Emergency("Deprem", "Göçük altındayız yardım edin"))
    }

    @Test
    fun testSegmentBasedFalsePositiveExceptions() {
        // Cümle/Segment bazlı istisna testi: İstisna içeren cümle atlanır, aynı mesajdaki diğer acil durum cümlesi YAKALANIR.
        assertTrue(
            EmergencyMatcher.isTier1Emergency(
                "Doktora Tezi",
                "Doktora tezi hazırlıyorum. Ancak kaza geçirdim, acil hastaneye gidiyorum."
            ),
            "Doktora tezi içeren ilk cümle veto edilmeli ama kaza/hastane içeren ikinci cümle acil durum olarak yakalanmalı."
        )

        assertTrue(
            EmergencyMatcher.isTier1Emergency(
                "İlan ve Sağlık",
                "Acil satılık araba ilanı verdim. Fakat babam fenalaştı hastanedeyiz."
            ),
            "Acil satılık veto edilmeli ama babam fenalaştı hastanedeyiz acil durum olarak yakalanmalı."
        )

        assertTrue(
            EmergencyMatcher.isTier1Emergency(
                "Acil Satılık",
                "Yardım edin kalp krizi geçiriyorum"
            ),
            "Title'daki 'Acil Satılık' istisnası title segmentinde kalmalı, noktayla ayrılmamış body'deki kalp krizi acil durumu veto edilmemeli."
        )

        // Sadece istisna içeren mesajlar FALSE dönmeli
        assertFalse(EmergencyMatcher.isTier1Emergency("Doktora Tezi", "Tıp fakültesinde doktora tezi sunumu yapıyorum"))
        assertFalse(EmergencyMatcher.isTier1Emergency("Satılık Araba", "Acil satılık 2020 model otomobil"))
        assertFalse(EmergencyMatcher.isTier1Emergency("TV Haber", "Acil yayın başladı kaçırmayın"))
    }

    @Test
    fun testSingleLetterSuffixCollisionNegatives() {
        // Tek harfli eklerin (-e/-a/-i/-ı/-u/-ü) günlük kelimelerle çakışmadığını gösteren negatif senaryolar (Tamamı FALSE dönmeli)
        assertFalse(EmergencyMatcher.isTier1Emergency("Mobilya", "Yeni kurye ile kırmızı baza aldım"))
        assertFalse(EmergencyMatcher.isTier1Emergency("Çekiliş", "TOKİ kura sonuçları açıklandı"))
        assertFalse(EmergencyMatcher.isTier1Emergency("Banyo", "Otel odasında bide var mı"))
        assertFalse(EmergencyMatcher.isTier1Emergency("Market", "Ürün fiyatı kilo başına hesaplandı"))
        assertFalse(EmergencyMatcher.isTier1Emergency("Sanayi", "Polisaj makinesi çalışıyor"))
        assertFalse(EmergencyMatcher.isTier1Emergency("İş", "Acilen geri dönüş yapmanızı rica ederim"))
        assertFalse(EmergencyMatcher.isTier1Emergency("Yarış", "Arkadaşım büyük ikramiyeyi kazandı"))
        assertFalse(EmergencyMatcher.isTier1Emergency("Market", "Dükkan bugün açık mı?"))
        assertFalse(EmergencyMatcher.isTier1Emergency("Giyim", "Üzerime kırmızı kazak giydim"))
    }

    @Test
    fun testTurkishStemmerAndSuffixInvariance() {
        // Çekim Ekleri (NBT-023b KMP Stemmer Testleri: kazaya, kazayı, polise, hastaneye, yangında)
        assertTrue(EmergencyMatcher.isTier1Emergency("Trafik", "Araç kazaya karıştı acil gelin")) // kazaya -> kaza
        assertTrue(EmergencyMatcher.isTier1Emergency("Olay", "Tanıklar kazayı polise bildirdi")) // kazayı -> kaza, polise -> polis
        assertTrue(EmergencyMatcher.isTier1Emergency("Sağlık", "Babam hastaneye kaldırıldı doktora götürün")) // hastaneye -> hastane, doktora -> doktor
        assertTrue(EmergencyMatcher.isTier1Emergency("Acil", "Evimizde yangında mahsur kaldık")) // yangında -> yangın
        assertTrue(EmergencyMatcher.isTier1Emergency("Kaza", "Olay yerinde polisler var")) // polisler -> polis
        assertTrue(EmergencyMatcher.isTier2TimeSensitive("Evcil Hayvan", "Kedim kayboldu gören var mı")) // kedim -> kedi
    }

    @Test
    fun testTier2TimeSensitiveCases() {
        assertTrue(EmergencyMatcher.isTier2TimeSensitive("Kargo", "Kurye kapıda teslimat yapacak"))
        assertTrue(EmergencyMatcher.isTier2TimeSensitive("Tesisat", "Evde su sızıntısı var usta lazım"))
        assertTrue(EmergencyMatcher.isTier2TimeSensitive("Okul", "Kreşten arıyorlar çocuğun ateşi yükseldi"))
        assertTrue(EmergencyMatcher.isTier2TimeSensitive("Ulaşım", "Uçak kapısı kapanıyor acele edin"))
    }

    @Test
    fun testPanikCharCollapsing() {
        assertTrue(EmergencyMatcher.isTier1Emergency("ACİLLLL", "Hemennn ambulansss çağırın"))
        assertTrue(EmergencyMatcher.isTier1Emergency("KAZAAAA", "Kaza yaptıkkk"))
    }
}

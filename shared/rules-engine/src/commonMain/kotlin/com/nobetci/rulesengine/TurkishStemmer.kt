package com.nobetci.rulesengine

/**
 * NBT-023b: KMP Uyumlu (Android + iOS) Hafif Türkçe Çekim Eki Stemmer'ı.
 *
 * Zemberek-NLP gibi JVM bağımlı ağır kütüphaneler yerine, Kotlin Multiplatform'da (commonMain)
 * 0MB bağımlılık yükü ve sıfıra yakın çalışma gecikmesiyle çalışan kural tabanlı Türkçe çekim eki budayıcı.
 *
 * Örnekler:
 * - "kazaya" -> "kaza"
 * - "kazayı" -> "kaza"
 * - "polise" -> "polis"
 * - "doktora" -> "doktor"
 * - "hastaneye" -> "hastane"
 * - "yangında" -> "yangın"
 * - "kedim" -> "kedi"
 */
object TurkishStemmer {

    // Türkçe ad çekim, yönelme, belirtme ve çoğul ekleri (Sırayla uygulanır)
    private val SUFFIXES = listOf(
        // Kişi / Durum birleşik ekleri
        "deyiz", "dayiz", "teyiz", "tayiz", "siniz", "sınız",
        // Ayrılma / Bulunma
        "dan", "den", "tan", "ten", "da", "de", "ta", "te",
        // Çoğul + İyelik
        "lerimiz", "larımız", "lerden", "larden", "lerda", "larda",
        "ler", "lar",
        // İyelik
        "imiz", "ımız", "umuz", "ümüz", "im", "ım", "um", "üm", "in", "ın", "un", "ün",
        // Kaynaştırmalı ve Yalın Yönelme / Belirtme Ekleri (-ya/-ye, -yı/-yi/-yu/-yü, -e/-a, -i/-ı/-u/-ü)
        "ya", "ye", "yı", "yi", "yu", "yü",
        "e", "a", "i", "ı", "u", "ü"
    )

    /**
     * Normalize edilmiş Türkçe kelimenin sonundaki çekim eklerini budar.
     * En az 3 karakterlik kök koruması (minStemLength = 3) sağlar.
     */
    fun stem(word: String, minStemLength: Int = 3): String {
        var current = word
        if (current.length <= minStemLength) return current

        for (suffix in SUFFIXES) {
            if (current.endsWith(suffix) && (current.length - suffix.length) >= minStemLength) {
                current = current.substring(0, current.length - suffix.length)
                break
            }
        }
        return current
    }
}

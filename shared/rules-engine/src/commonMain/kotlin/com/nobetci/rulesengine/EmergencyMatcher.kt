package com.nobetci.rulesengine

import com.nobetci.domain.HashUtil

/**
 * NBT-023 / NBT-023b: Katman 1 Acil Durum & Zamana Duyarlı İki Seviyeli (Tier 1 / Tier 2) Ön-Filtre Motoru.
 *
 * Özellikler:
 * 1. Cümle / Segment Bazlı False-Positive Filtresi (İstisna eşleşen cümle veto edilir, mesajın diğer cümleleri değerlendirilir)
 * 2. Pre-Normalized Statik Setler (Bir kez hesaplanır)
 * 3. Multi-Word Öbekler İçin Substring & N-Gram (2/3-gram) Kayan Pencere Fuzzy Levenshtein Eşleşmesi
 * 4. Kısa Kelimeler (<= 5 harf: acil, kaza, doktor, polis) İçin Fuzzy Kapatma (Exact Token Eşleşmesi)
 * 5. KMP Uyumlu (Android + iOS) Hafif Türkçe Suffix Stripper / Stemmer (NBT-023b)
 */
object EmergencyMatcher {

    // 1. Negatif İstisna Kalıpları (Reklam, İlan, Fırsat, Akademik Doktora) - Ön-normalize edilmiş
    private val FALSE_POSITIVE_EXCEPTIONS: List<String> = listOf(
        "acil yayın", "acil satılık", "acil uygun", "acil ilan",
        "acil indirim", "acil fırsat", "acil kiralık", "acil ilanlar",
        "doktora yapıyorum", "doktora yaptım", "doktora tezi", "doktora öğrencisi"
    ).map { HashUtil.normalizeTurkish(it) }

    // TIER 1 Kısa Kökler (<= 5 harf: Exact Match veya Stemmer Match, Levenshtein KAPALI)
    private val TIER1_SHORT_ROOTS: Set<String> = setOf(
        "acil", "kaza", "doktor", "polis", "serum", "enkaz", "göçük", "imdat"
    ).map { HashUtil.normalizeTurkish(it) }.toSet()

    // TIER 1 Uzun Kökler (> 5 harf: Stemmer + Orantılı Levenshtein Fuzzy AKTİF)
    private val TIER1_LONG_ROOTS: Set<String> = setOf(
        "ambulans", "hastane", "hastanedeyiz", "fenalaştı",
        "bayıldı", "yangın", "itfaiye", "deprem", "hırsız"
    ).map { HashUtil.normalizeTurkish(it) }.toSet()

    // TIER 1 Çok Kelimeli Öbekler (N-Gram Fuzzy AKTİF)
    private val TIER1_MULTI_ROOTS: List<String> = listOf(
        "kalp krizi", "yoğun bakım", "kan ihtiyacı", "yardım edin",
        "kapıyı zorluyorlar", "şüpheli işlem", "izinsiz erişim",
        "kartınız bloke", "hesabınız kilitlendi", "fraud uyarısı"
    ).map { HashUtil.normalizeTurkish(it) }

    // TIER 2 Kısa Kökler
    private val TIER2_SHORT_ROOTS: Set<String> = setOf(
        "kedi", "köpek"
    ).map { HashUtil.normalizeTurkish(it) }.toSet()

    // TIER 2 Uzun ve Çok Kelimeli Öbekler
    private val TIER2_MULTI_ROOTS: List<String> = listOf(
        "çilingir", "veteriner", "zehirlendi", "kurye kapıda", "zil çalıyor",
        "paketiniz geri dönecek", "su basıyor", "su sızıntısı", "gaz kokusu",
        "asansörde kaldım", "şalter attı", "ateşi yükseldi", "okuldan aradılar",
        "kreşten arıyorlar", "servis kaçtı", "kedi kayboldu", "köpek kayboldu",
        "kapı kapanıyor", "uçak kalkıyor", "otobüs kalkmak üzere", "son çağrı", "rötar oldu"
    ).map { HashUtil.normalizeTurkish(it) }

    /**
     * Panik durumundaki ardışık harf uzatmalarını sıkıştırır ("acillll" -> "acil").
     */
    fun collapseRepeatedChars(text: String): String {
        return text.replace(Regex("(.)\\1{2,}"), "$1")
    }

    /**
     * Title ve Body metinlerini ayrı ayrı cümle sınırlarına göre (. ! ? ; \n) segmentlere böler ve birleştirir.
     * Title ve Body bağımsız segmentler olarak ele alınır, böylece title'daki bir istisna body'deki acil durumu veto etmez.
     */
    private fun getSegments(rawTitle: String, rawBody: String): List<String> {
        val titleSegments = rawTitle.split(Regex("[.!?;\n]+")).filter { it.isNotBlank() }
        val bodySegments = rawBody.split(Regex("[.!?;\n]+")).filter { it.isNotBlank() }
        return titleSegments + bodySegments
    }

    /**
     * TIER 1 Hayat Güvenliği & Kritik İkazlar Kontrolü (VIP-Bypass, Odağı Kırar)
     */
    fun isTier1Emergency(rawTitle: String, rawBody: String): Boolean {
        val segments = getSegments(rawTitle, rawBody)
        if (segments.isEmpty()) return false

        for (segment in segments) {
            val collapsed = collapseRepeatedChars(segment)
            val normalized = HashUtil.normalizeTurkish(collapsed)

            // a) Cümle bazlı istisna kontrolü: Bu cümlede istisna (reklam/tez vb.) varsa sadece bu cümleyi atla
            val isExceptionInSegment = FALSE_POSITIVE_EXCEPTIONS.any { normalized.contains(it) }
            if (isExceptionInSegment) {
                continue
            }

            // b) Çok Kelimeli Öbekler (Substring)
            for (phrase in TIER1_MULTI_ROOTS) {
                if (normalized.contains(phrase)) return true
            }

            val tokens = normalized.split(Regex("[^a-zA-Z0-9çğıöşüÇĞİÖŞÜ]+")).filter { it.isNotBlank() }

            // c) Çok Kelimeli Öbekler (2-gram ve 3-gram Sliding Window Fuzzy Levenshtein)
            if (tokens.size >= 2) {
                val nGrams = mutableListOf<String>()
                for (i in 0 until tokens.size - 1) {
                    nGrams.add("${tokens[i]} ${tokens[i + 1]}")
                    if (i < tokens.size - 2) {
                        nGrams.add("${tokens[i]} ${tokens[i + 1]} ${tokens[i + 2]}")
                    }
                }
                for (nGram in nGrams) {
                    for (phrase in TIER1_MULTI_ROOTS) {
                        val maxAllowed = (phrase.length * 0.20f).toInt().coerceAtLeast(1)
                        if (levenshteinDistance(nGram, phrase) <= maxAllowed) {
                            return true
                        }
                    }
                }
            }

            // d) Tek Kelimeli Token Eşleşmesi (Stemmer + Exact Match + Levenshtein)
            for (token in tokens) {
                if (token.length < 3) continue
                val stemmedToken = TurkishStemmer.stem(token)

                // Kısa kökler (<= 5 harf): Sadece birebir eşleşme veya stemmer eşleşmesi (Levenshtein KAPALI)
                if (TIER1_SHORT_ROOTS.contains(token) || TIER1_SHORT_ROOTS.contains(stemmedToken)) {
                    return true
                }

                // Uzun kökler (> 5 harf): Exact, Stemmed veya Orantılı Levenshtein Fuzzy
                for (root in TIER1_LONG_ROOTS) {
                    if (token == root || stemmedToken == root) return true
                    val maxAllowed = (root.length * 0.25f).toInt().coerceAtLeast(1)
                    if (levenshteinDistance(token, root) <= maxAllowed || levenshteinDistance(stemmedToken, root) <= maxAllowed) {
                        return true
                    }
                }
            }
        }

        return false
    }

    /**
     * TIER 2 Zamana Duyarlı İkazlar Kontrolü (VIP-Bypass Yapmaz, Odağı Kırmaz)
     */
    fun isTier2TimeSensitive(rawTitle: String, rawBody: String): Boolean {
        val segments = getSegments(rawTitle, rawBody)
        if (segments.isEmpty()) return false

        for (segment in segments) {
            val collapsed = collapseRepeatedChars(segment)
            val normalized = HashUtil.normalizeTurkish(collapsed)

            // a) Çok Kelimeli Öbekler
            for (phrase in TIER2_MULTI_ROOTS) {
                if (normalized.contains(phrase)) return true
            }

            val tokens = normalized.split(Regex("[^a-zA-Z0-9çğıöşüÇĞİÖŞÜ]+")).filter { it.isNotBlank() }

            if (tokens.size >= 2) {
                val nGrams = mutableListOf<String>()
                for (i in 0 until tokens.size - 1) {
                    nGrams.add("${tokens[i]} ${tokens[i + 1]}")
                    if (i < tokens.size - 2) {
                        nGrams.add("${tokens[i]} ${tokens[i + 1]} ${tokens[i + 2]}")
                    }
                }
                for (nGram in nGrams) {
                    for (phrase in TIER2_MULTI_ROOTS) {
                        val maxAllowed = (phrase.length * 0.20f).toInt().coerceAtLeast(1)
                        if (levenshteinDistance(nGram, phrase) <= maxAllowed) {
                            return true
                        }
                    }
                }
            }

            // b) Tek Kelimeli Kökler (Stemmer Dahil)
            for (token in tokens) {
                if (token.length < 3) continue
                val stemmedToken = TurkishStemmer.stem(token)
                if (TIER2_SHORT_ROOTS.contains(token) || TIER2_SHORT_ROOTS.contains(stemmedToken)) {
                    return true
                }
            }
        }

        return false
    }

    private fun levenshteinDistance(s1: String, s2: String): Int {
        val dp = Array(s1.length + 1) { IntArray(s2.length + 1) }
        for (i in 0..s1.length) dp[i][0] = i
        for (j in 0..s2.length) dp[0][j] = j
        for (i in 1..s1.length) {
            for (j in 1..s2.length) {
                val cost = if (s1[i - 1] == s2[j - 1]) 0 else 1
                dp[i][j] = minOf(
                    dp[i - 1][j] + 1,
                    dp[i][j - 1] + 1,
                    dp[i - 1][j - 1] + cost
                )
            }
        }
        return dp[s1.length][s2.length]
    }
}

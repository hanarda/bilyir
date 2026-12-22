# 🚨 NBT-023: İki Seviyeli (Tiered) Acil Durum & Algoritmik Ön-Filtre Taslağı

Bu doküman, B2C (genel tüketici) odaklı Nöbetçi uygulaması için **Katman 1 / Acil Durum ve Zamana Duyarlı Ön-Filtresi** kelime kütüphanesini, **N-Gram Kayan Pencere & Kısa Kelime Fuzzy Korumasını** ve **Statik Ön-Hesaplanmış Algoritma Tasarımını** tanımlar.

---

## 🎯 Seviyelendirme (Tiering) ve Mimari Kurallar

### 🚨 TIER 1: Hayat Güvenliği & Kritik İkazlar (VIP-Bypass, Odağı Kırar)
- **Ayrıcalık:** En üst düzey VIP/Acil kapısı. Odak modunu (Do Not Disturb) bile kırabilir, anında sesli/görsel uyarı verir.
- **Kapsam:** Yalnızca hayat güvenliği, ağır kaza, yangın/afet, can emniyeti ve ciddi finansal sahtekarlık (fraud) durumları.

### ⏳ TIER 2: Zamana Duyarlı İkazlar (VIP-Bypass Yapmaz, Odağı Kırmaz)
- **Ayrıcalık:** VIP/Acil bypass kapısına girmemeli; odağı KIRMAZ. Normal bildirim akışında üst sıraya taşınır.
- **Kapsam:** Kurye kapıda, kargo teslimatı, su sızıntısı, evcil hayvan aciliyeti, okul/kreş araması, uçak rötarları.

---

## 🛑 1. En Başta Çalışan False-Positive Koruması (Negatif Kontrol)

Metinde reklam, ilan veya yayın sıfatı olarak geçen ifadeler en başta elenir:
- **İstisna İfadeleri:** `"acil yayın"`, `"acil satılık"`, `"acil uygun"`, `"acil ilan"`, `"acil indirim"`, `"acil fırsat"`, `"acil kiralık"`.
- *Kurallar:* Eğer metin bu kalıplardan birini içeriyorsa, **fonksiyon anında `false` döner** ve TIER 1 Acil Bypass iptal edilir.

---

## 🛡️ 2. Kelime Bazlı Matching Kuralları (Kısa Kelime vs. Multi-Word N-Gram)

### A. Kısa Kelimelerde (<= 5 Harf) Fuzzy Kapatma Nedeni
- `acil` (4 harf) ↔ `açık` (normalized: `acik`) ➔ Edit distance = 1 (`l` vs `k`)!
- `kaza` (4 harf) ↔ `kazak` (normalized: `kazak`) ➔ Edit distance = 1 (`k` ilavesi)!
- `doktor` (6 harf) ↔ `doktora` (normalized: `doktora`) ➔ Edit distance = 1 (`a` ilavesi)!

Kısa kelimelerde Levenshtein kapatılmış; sadece `collapseRepeatedChars()` harf sıkıştırma sonrası **Exact Token Match (`token == root`)** kuralı uygulanmıştır.

### B. Çok Kelimeli Öbeklerde (Multi-Word Phrases) N-Gram Fuzzy Eşleşmesi
- `"kalp krizi"`, `"şüpheli işlem"`, `"kurye kapıda"`, `"kan ihtiyacı"` gibi öbeklerde kullanıcıların yazım/harf hatası yapması durumunda (örneğin *"kalp krisi"*, *"supheli islemm"*, *"kurye kapidaaa"*) tespiti kaçırmamak için **2-gram ve 3-gram kayan pencere (Sliding Window) Levenshtein Fuzzy eşleşmesi** korumaya dahil edilmiştir.

### C. Türkçe Çekim Ekleri (NBT-023b Notu)
- Türkçe sondan eklemeli dil yapısı sebebiyle (`hastaneye`, `kedim`, `yangında`, `doktordan`, `polisler`) ek varyasyonlarının kök kelimeyle eşleşmesi için **NBT-023b: Türkçe Morfoloji & Stemmer Entegrasyonu (Zemberek-NLP Araştırması)** adında ayrı bir ticket açılmıştır.

---

## ⚡ Düzeltilmiş ve Tam Güvenli Algoritma Tasarımı

```kotlin
object EmergencyMatcher {

    // (1) En başta kontrol edilecek negatif false-positive kalıpları
    private val FALSE_POSITIVE_EXCEPTIONS = listOf(
        "acil yayin", "acil satilik", "acil uygun", "acil ilan",
        "acil indirim", "acil firsat", "acil kiralik"
    ).map { HashUtil.normalizeTurkish(it) }

    // TIER 1 Kısa Kökler (<= 5 harf: Sadece Exact Match, Levenshtein KAPALI)
    private val TIER1_SHORT_ROOTS = setOf(
        "acil", "kaza", "doktor", "polis", "serum", "enkaz", "gocuk", "imdat"
    ).map { HashUtil.normalizeTurkish(it) }.toSet()

    // TIER 1 Uzun Kökler (> 5 harf: Levenshtein Fuzzy Aktif)
    private val TIER1_LONG_ROOTS = setOf(
        "ambulans", "hastane", "hastanedeyiz", "fenalasti",
        "bayildi", "yangin", "itfaiye", "deprem", "hirsiz"
    ).map { HashUtil.normalizeTurkish(it) }.toSet()

    // TIER 1 Çok Kelimeli Öbekler (N-Gram Fuzzy Aktif)
    private val TIER1_MULTI_ROOTS = listOf(
        "kalp krizi", "yogun bakim", "kan ihtiyaci", "yardim edin",
        "kapiyi zorluyorlar", "supheli islem", "izinsiz erisim",
        "kartiniz bloke", "hesabiniz kilitlendi", "fraud uyarisi"
    ).map { HashUtil.normalizeTurkish(it) }

    // TIER 2 Kısa Kökler
    private val TIER2_SHORT_ROOTS = setOf(
        "kedi", "kopek"
    ).map { HashUtil.normalizeTurkish(it) }.toSet()

    // TIER 2 Uzun ve Çok Kelimeli Öbekler (N-Gram Fuzzy Aktif)
    private val TIER2_MULTI_ROOTS = listOf(
        "cilingir", "veteriner", "zehirlendi", "kurye kapida", "zil caliyor",
        "paketiniz geri donecek", "su basiyor", "su sizintisi", "gaz kokusu",
        "asansorde kaldim", "salter atti", "atesi yukseldi", "okuldan aradilar",
        "kresten ariyorlar", "servis kacti", "kedi kayboldu", "kopek kayboldu",
        "kapi kapaniyor", "ucak kalkiyor", "otobus kalkmak uzere", "son cagri", "rotar oldu"
    ).map { HashUtil.normalizeTurkish(it) }

    fun collapseRepeatedChars(text: String): String {
        return text.replace(Regex("(.)\\1{2,}"), "$1")
    }

    /**
     * TIER 1 Hayat Güvenliği Ön-Filtre Kontrolü (VIP-Bypass, Odağı Kırar)
     */
    fun isTier1Emergency(rawTitle: String, rawBody: String): Boolean {
        val fullText = "$rawTitle $rawBody"
        val collapsed = collapseRepeatedChars(fullText)
        val normalized = HashUtil.normalizeTurkish(collapsed)

        // a) Negatif İstisna Kontrolü (Reklam/İlan Filtresi)
        for (fp in FALSE_POSITIVE_EXCEPTIONS) {
            if (normalized.contains(fp)) {
                return false
            }
        }

        // b) Çok Kelimeli Öbekler (Substring + 2/3-Gram Kayan Pencere Fuzzy)
        for (phrase in TIER1_MULTI_ROOTS) {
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
                for (phrase in TIER1_MULTI_ROOTS) {
                    val maxAllowed = (phrase.length * 0.20f).toInt().coerceAtLeast(1)
                    if (levenshteinDistance(nGram, phrase) <= maxAllowed) {
                        return true
                    }
                }
            }
        }

        // c) Kısa Kökler Kontrolü (Levenshtein KAPALI, Sadece Birebir Kelime Eşleşmesi)
        for (token in tokens) {
            if (TIER1_SHORT_ROOTS.contains(token)) {
                return true
            }
        }

        // d) Uzun Kökler Kontrolü (Levenshtein Fuzzy AKTİF)
        for (token in tokens) {
            if (token.length < 4) continue
            for (root in TIER1_LONG_ROOTS) {
                if (token == root) return true
                val maxAllowed = (root.length * 0.25f).toInt().coerceAtLeast(1)
                if (levenshteinDistance(token, root) <= maxAllowed) {
                    return true
                }
            }
        }

        return false
    }

    /**
     * TIER 2 Zamana Duyarlı İkazlar Kontrolü (Odağı Kırmaz)
     */
    fun isTier2TimeSensitive(rawTitle: String, rawBody: String): Boolean {
        val fullText = "$rawTitle $rawBody"
        val collapsed = collapseRepeatedChars(fullText)
        val normalized = HashUtil.normalizeTurkish(collapsed)

        // a) Çok Kelimeli Öbekler (Substring + N-Gram Fuzzy)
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

        // b) Kısa Kökler
        for (token in tokens) {
            if (TIER2_SHORT_ROOTS.contains(token)) {
                return true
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
```

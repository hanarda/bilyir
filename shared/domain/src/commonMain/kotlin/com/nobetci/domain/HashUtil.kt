package com.nobetci.domain

/**
 * Metin işleme ve SHA-256 hash hesaplama yardımcı sınıfı.
 *
 * KRİTİK GİZLİLİK VE BELİRLENİRLİK (DETERMINISTIC) KURALLARI:
 * 1. Saf Kotlin implementasyonudur — hiçbir platform SDK'sına (java.security veya CommonCrypto) bağımlı değildir.
 * 2. Türkçe karakterleri (İ/i, I/ı vb.) platform bağımsız aynı şekilde normalize eder.
 * 3. Aynı girdi her zaman (Android, iOS, JVM) 64 karakterlik aynı hex çıktıyı üretir.
 */
object HashUtil {
    /**
     * Verilen metnin SHA-256 digest'ini 64 karakterlik hex dizgisi olarak döner.
     */
    fun sha256(input: String): String = sha256(input.encodeToByteArray())

    /**
     * Verilen byte dizisinin SHA-256 digest'ini hex olarak döner.
     */
    fun sha256(bytes: ByteArray): String {
        val messageDigest = computeSha256(bytes)
        val hexChars = CharArray(64)
        for (i in messageDigest.indices) {
            val v = messageDigest[i].toInt() and 0xFF
            hexChars[i * 2] = HEX_ARRAY[v ushr 4]
            hexChars[i * 2 + 1] = HEX_ARRAY[v and 0x0F]
        }
        return String(hexChars)
    }

    /**
     * Türkçe karakterleri platformlar arası tutarlı bir şekilde küçük harfe dönüştürür
     * ve fazla boşlukları temizler.
     *
     * Örn: "ŞÜPHELİ İŞLEM  Işık" -> "şüpheli işlem ışık"
     */
    fun normalizeTurkish(input: String): String {
        if (input.isEmpty()) return ""

        val sb = StringBuilder(input.length)
        for (ch in input) {
            val lowerCh =
                when (ch) {
                    'İ' -> 'i'
                    'I' -> 'ı'
                    'Ş' -> 'ş'
                    'Ğ' -> 'ğ'
                    'Ü' -> 'ü'
                    'Ö' -> 'ö'
                    'Ç' -> 'ç'
                    else -> ch.lowercaseChar()
                }
            sb.append(lowerCh)
        }
        return sb.toString()
    }

    /**
     * Metinden emoji, denetim karakterleri ve fazla boşlukları temizler.
     */
    fun sanitizeText(input: String): String {
        if (input.isEmpty()) return ""

        val normalized = normalizeTurkish(input)
        val sb = StringBuilder(normalized.length)
        var lastWasSpace = false

        for (i in 0 until normalized.length) {
            val codePoint = normalized[i].code

            // Tab, newline, carriage return veya boşluk -> tek boşluk yap
            if (codePoint == 0x20 || codePoint == 0x09 || codePoint == 0x0A || codePoint == 0x0D) {
                if (!lastWasSpace && sb.isNotEmpty()) {
                    sb.append(' ')
                    lastWasSpace = true
                }
                continue
            }

            // Emojileri ve basılamayan özel karakterleri filtrele (Surrogate pair ve emoji aralıkları)
            if (isEmojiOrControlCharacter(codePoint)) {
                continue
            }

            sb.append(normalized[i])
            lastWasSpace = false
        }

        return sb.toString().trim()
    }

    /**
     * Bildirim içeriğini normalize eder, temizler ve SHA-256 hash'ini üretir.
     */
    fun hashNotificationContent(content: String): String {
        val sanitized = sanitizeText(content)
        return sha256(sanitized)
    }

    private fun isEmojiOrControlCharacter(codePoint: Int): Boolean {
        // Kontrol karakterleri (0x00 - 0x1F hariç tab/lf/cr, ve 0x7F - 0x9F)
        if (codePoint in 0x00..0x08 || codePoint in 0x0E..0x1F || codePoint in 0x7F..0x9F) {
            return true
        }
        // General Emoji & Symbol ranges (High surrogates & Miscellaneous Symbols)
        if (codePoint in 0xD800..0xDFFF) {
            return true
        }
        return false
    }

    // ────────────────────────────────────────────────────────────────────────
    // SAF KOTLIN SHA-256 ALGORİTMASI (FIPS PUB 180-4 Standardı)
    // ────────────────────────────────────────────────────────────────────────

    private val HEX_ARRAY = "0123456789abcdef".toCharArray()

    private val K =
        intArrayOf(
            0x428a2f98.toInt(),
            0x71374491.toInt(),
            0xb5c0fbcf.toInt(),
            0xe9b5dba5.toInt(),
            0x3956c25b,
            0x59f111f1,
            0x923f82a4.toInt(),
            0xab1c5ed5.toInt(),
            0xd807aa98.toInt(),
            0x12835b01,
            0x243185be,
            0x550c7dc3,
            0x72be5d74,
            0x80deb1fe.toInt(),
            0x9bdc06a7.toInt(),
            0xc19bf174.toInt(),
            0xe49b69c1.toInt(),
            0xefbe4786.toInt(),
            0x0fc19dc6,
            0x240ca1cc,
            0x2de92c6f,
            0x4a7484aa,
            0x5cb0a9dc,
            0x76f988da,
            0x983e5152.toInt(),
            0xa831c66d.toInt(),
            0xb00327c8.toInt(),
            0xbf597fc7.toInt(),
            0xc6e00bf3.toInt(),
            0xd5a79147.toInt(),
            0x06ca6351,
            0x14292967,
            0x27b70a85,
            0x2e1b2138,
            0x4d2c6dfc,
            0x53380d13,
            0x650a7354,
            0x766a0abb,
            0x81c2c92e.toInt(),
            0x92722c85.toInt(),
            0xa2bfe8a1.toInt(),
            0xa81a664b.toInt(),
            0xc24b8b70.toInt(),
            0xc76c51a3.toInt(),
            0xd192e819.toInt(),
            0xd6990624.toInt(),
            0xf40e3585.toInt(),
            0x106aa070,
            0x19a4c116,
            0x1e376c08,
            0x2748774c,
            0x34b0bcb5,
            0x391c0cb3,
            0x4ed8aa4a,
            0x5b9cca4f,
            0x682e6ff3,
            0x748f82ee,
            0x78a5636f,
            0x84c87814.toInt(),
            0x8cc70208.toInt(),
            0x90befffa.toInt(),
            0xa4506ceb.toInt(),
            0xbef9a3f7.toInt(),
            0xc67178f2.toInt(),
        )

    private fun computeSha256(bytes: ByteArray): ByteArray {
        val h0 = 0x6a09e667
        val h1 = 0xbb67ae85.toInt()
        val h2 = 0x3c6ef372
        val h3 = 0xa54ff53a.toInt()
        val h4 = 0x510e527f
        val h5 = 0x9b05688c.toInt()
        val h6 = 0x1f83d9ab
        val h7 = 0x5be0cd19

        var state0 = h0
        var state1 = h1
        var state2 = h2
        var state3 = h3
        var state4 = h4
        var state5 = h5
        var state6 = h6
        var state7 = h7

        val bitLength = bytes.size.toLong() * 8
        val paddedLength = ((bytes.size + 9 + 63) / 64) * 64
        val padded = ByteArray(paddedLength)
        bytes.copyInto(padded)
        padded[bytes.size] = 0x80.toByte()

        for (i in 0 until 8) {
            padded[paddedLength - 1 - i] = (bitLength ushr (i * 8)).toByte()
        }

        val w = IntArray(64)

        var chunkOffset = 0
        while (chunkOffset < paddedLength) {
            for (i in 0 until 16) {
                val j = chunkOffset + i * 4
                w[i] = ((padded[j].toInt() and 0xFF) shl 24) or
                    ((padded[j + 1].toInt() and 0xFF) shl 16) or
                    ((padded[j + 2].toInt() and 0xFF) shl 8) or
                    (padded[j + 3].toInt() and 0xFF)
            }

            for (i in 16 until 64) {
                val s0 = w[i - 15].rotateRight(7) xor w[i - 15].rotateRight(18) xor (w[i - 15] ushr 3)
                val s1 = w[i - 2].rotateRight(17) xor w[i - 2].rotateRight(19) xor (w[i - 2] ushr 10)
                w[i] = w[i - 16] + s0 + w[i - 7] + s1
            }

            var a = state0
            var b = state1
            var c = state2
            var d = state3
            var e = state4
            var f = state5
            var g = state6
            var h = state7

            for (i in 0 until 64) {
                val s1 = e.rotateRight(6) xor e.rotateRight(11) xor e.rotateRight(25)
                val ch = (e and f) xor (e.inv() and g)
                val temp1 = h + s1 + ch + K[i] + w[i]
                val s0 = a.rotateRight(2) xor a.rotateRight(13) xor a.rotateRight(22)
                val maj = (a and b) xor (a and c) xor (b and c)
                val temp2 = s0 + maj

                h = g
                g = f
                f = e
                e = d + temp1
                d = c
                c = b
                b = a
                a = temp1 + temp2
            }

            state0 += a
            state1 += b
            state2 += c
            state3 += d
            state4 += e
            state5 += f
            state6 += g
            state7 += h

            chunkOffset += 64
        }

        val result = ByteArray(32)
        writeInt(result, 0, state0)
        writeInt(result, 4, state1)
        writeInt(result, 8, state2)
        writeInt(result, 12, state3)
        writeInt(result, 16, state4)
        writeInt(result, 20, state5)
        writeInt(result, 24, state6)
        writeInt(result, 28, state7)
        return result
    }

    private fun writeInt(
        array: ByteArray,
        offset: Int,
        value: Int,
    ) {
        array[offset] = (value ushr 24).toByte()
        array[offset + 1] = (value ushr 16).toByte()
        array[offset + 2] = (value ushr 8).toByte()
        array[offset + 3] = value.toByte()
    }
}

package com.nobetci.aiinference

import com.nobetci.domain.Kategori
import kotlinx.serialization.json.Json

/**
 * LiteRT-LM / Gemma 3 270M prompt formatlayıcısı ve JSON yanıt ayrıştırıcısı (NBT-LORA-005).
 */
object LlmPromptFormatter {
    private val jsonInstance =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

    fun formatPrompt(
        baslik: String,
        govde: String,
        paketAdi: String? = null,
        fewShotOrnekler: List<FewShotOrnek> = emptyList(),
    ): String {
        val systemInstruction =
            """
            Sen Nöbetçi bildirim sınıflandırıcısısın. Verilen bildirim metnini ve bağlamı analiz ederek yalnızca şu kategorilerden birini döndür: ACIL, FIRSAT, BULTENSEL, SOSYAL, SISTEM. Ayrıca kısa bir gerekçe (max 1 cümle) ve 0.0-1.0 güven skoru ver. Cevabı tam olarak şu JSON formatında yaz:
            {"kategori": "...", "guvenSkoru": 0.XX, "gerekce": "..."}
            """.trimIndent()

        val fewShotSection =
            if (fewShotOrnekler.isNotEmpty()) {
                val examplesFormatted =
                    fewShotOrnekler.joinToString("\n\n") { ex ->
                        val pkgPart = if (ex.paketAdi != null) "Paket: ${ex.paketAdi}\n" else ""
                        """
                        [Örnek]
                        ${pkgPart}Başlık: ${ex.baslik}
                        Metin: ${ex.govde}
                        Cevap: {"kategori": "${ex.kategori.name}", "guvenSkoru": 0.95, "gerekce": "${ex.gerekce ?: ""}"}
                        """.trimIndent()
                    }
                "\n\n--- HIZLI ÖRNEKLER (FEW-SHOT) ---\n$examplesFormatted\n---------------------------------\n"
            } else {
                ""
            }

        val targetPkgPart = if (paketAdi != null) "Paket: $paketAdi\n" else ""

        return """
            $systemInstruction$fewShotSection

            [ANALİZ EDİLECEK BİLDİRİM]
            ${targetPkgPart}Başlık: $baslik
            Metin: $govde
            Bağlam: Serbest
            """.trimIndent()
    }

    fun parseResponse(
        rawResponse: String,
        defaultBaslik: String,
    ): LlmInferenceResult =
        try {
            val cleaned = cleanJsonText(rawResponse)
            
            // JSON içerisindeki "guven" alanını "guvenSkoru" standartına dönüştür
            val normalizedJson = cleaned
                .replace("\"guven\":", "\"guvenSkoru\":")
                
            val parsedResult = jsonInstance.decodeFromString<LlmInferenceResult>(normalizedJson)
            parsedResult
        } catch (e: Exception) {
            // Standart JSON decode başarısız olursa esnek regex / fallback çözümü kullan
            val parsedCategory = inferCategoryFromText(rawResponse)
            val extractedConfidence = extractConfidenceFromText(rawResponse)
            val extractedReason = extractReasonFromText(rawResponse) ?: "Gemma 3 sezgisel çıkarım sonucu"

            LlmInferenceResult(
                kategori = parsedCategory,
                guvenSkoru = extractedConfidence,
                gerekce = extractedReason,
                ozet = defaultBaslik,
            )
        }

    private fun cleanJsonText(text: String): String {
        var result = text.trim()
        if (result.startsWith("```json")) {
            result = result.removePrefix("```json")
        } else if (result.startsWith("```")) {
            result = result.removePrefix("```")
        }
        if (result.endsWith("```")) {
            result = result.removeSuffix("```")
        }
        return result.trim()
    }

    private fun inferCategoryFromText(text: String): Kategori {
        val lower = text.lowercase()
        return when {
            lower.contains("\"acil\"") || lower.contains("'acil'") || lower.contains("acil") -> Kategori.ACIL
            lower.contains("\"firsat\"") || lower.contains("'firsat'") || lower.contains("firsat") || lower.contains("fırsat") -> Kategori.FIRSAT
            lower.contains("\"sosyal\"") || lower.contains("'sosyal'") || lower.contains("sosyal") -> Kategori.SOSYAL
            lower.contains("\"sistem\"") || lower.contains("'sistem'") || lower.contains("sistem") -> Kategori.SISTEM
            else -> Kategori.BULTENSEL
        }
    }

    private fun extractConfidenceFromText(text: String): Float {
        val match = Regex(""""(?:guven|guvenSkoru)"\s*:\s*([0-9.]+)""").find(text)
        return match?.groupValues?.get(1)?.toFloatOrNull() ?: 0.85f
    }

    private fun extractReasonFromText(text: String): String? {
        val match = Regex(""""(?:gerekce)"\s*:\s*"([^"]+)"""").find(text)
        return match?.groupValues?.get(1)
    }
}

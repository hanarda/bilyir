package com.nobetci.aiinference

/**
 * LiteRT-LM (Gemma 3 270M) yerel çıkarım motoru konfigürasyon parametreleri.
 */
data class LlmEngineConfig(
    val modelPath: String? = null,
    val maxTokens: Int = 128,
    val temperature: Float = 0.2f,
    val topK: Int = 40,
    val isMockMode: Boolean = true,
)

package com.nobetci.domain

import kotlinx.serialization.Serializable

/**
 * NBT-031: iOS Shortcuts (Siri Kestirmeler / AppIntents) veri modeli ve eylem yöneticisi.
 */
@Serializable
enum class ShortcutActionType {
    BULLETIN_SUMMARY,
    SET_BAGLAM,
    GET_BAGLAM_STATUS,
}

@Serializable
data class IosShortcutRequest(
    val actionType: ShortcutActionType,
    val targetBaglam: BaglamDurumu? = null,
    val parameters: Map<String, String> = emptyMap(),
)

@Serializable
data class IosShortcutResponse(
    val success: Boolean,
    val resultMessage: String,
    val currentBaglam: BaglamDurumu,
    val deepLinkUri: String? = null,
)

object IosShortcutHandler {

    /**
     * iOS Kestirmeler (App Intents) isteklerini işler ve sonuc yanıtını döndürür.
     */
    fun handleShortcutRequest(
        request: IosShortcutRequest,
        currentBaglam: BaglamDurumu,
    ): IosShortcutResponse {
        return when (request.actionType) {
            ShortcutActionType.BULLETIN_SUMMARY -> {
                val deepLink = DeepLinkGenerator.buildBultenDeepLink("bulten-shortcut")
                IosShortcutResponse(
                    success = true,
                    resultMessage = "Özet bülteni hazırlama komutu tetiklendi.",
                    currentBaglam = currentBaglam,
                    deepLinkUri = deepLink,
                )
            }
            ShortcutActionType.SET_BAGLAM -> {
                val newBaglam = request.targetBaglam ?: BaglamDurumu.SERBEST
                IosShortcutResponse(
                    success = true,
                    resultMessage = "Bağlam durumu $newBaglam olarak güncellendi.",
                    currentBaglam = newBaglam,
                )
            }
            ShortcutActionType.GET_BAGLAM_STATUS -> {
                IosShortcutResponse(
                    success = true,
                    resultMessage = "Mevcut bağlam durumu: $currentBaglam",
                    currentBaglam = currentBaglam,
                )
            }
        }
    }
}

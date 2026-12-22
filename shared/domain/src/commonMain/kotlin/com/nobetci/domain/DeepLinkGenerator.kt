package com.nobetci.domain

/**
 * NBT-029: Özet bültenleri, grupları ve tekil öğeleri için standart Deep Link URI üreticisi ve ayrıştırıcısı.
 */
object DeepLinkGenerator {

    const val SCHEME = "nobetci"
    const val HOST_BULTEN = "bulten"
    const val HOST_APP = "app"
    const val HOST_DETAIL = "detail"

    /**
     * Bülten detay ekranı için Deep Link üretir: nobetci://bulten/{bultenId}
     */
    fun buildBultenDeepLink(bultenId: String): String {
        return "$SCHEME://$HOST_BULTEN/$bultenId"
    }

    /**
     * Belirli bir uygulama grubu için Deep Link üretir: nobetci://app/{paketAdi}
     */
    fun buildAppDeepLink(paketAdi: String): String {
        return "$SCHEME://$HOST_APP/$paketAdi"
    }

    /**
     * Bülten içindeki spesifik bildirim öğesi için Deep Link üretir: nobetci://bulten/{bultenId}?item={bildirimId}
     */
    fun buildItemDeepLink(bultenId: String, bildirimId: String): String {
        return "$SCHEME://$HOST_BULTEN/$bultenId?item=$bildirimId"
    }

    /**
     * Deep Link URI dizgesini ayrıştırır (parse).
     */
    fun parseDeepLink(uriString: String): OzetDeepLink {
        val trimmed = uriString.trim()
        if (!trimmed.startsWith("$SCHEME://")) {
            return OzetDeepLink(
                rawUri = uriString,
                hedef = DeepLinkHedef.VARSAYILAN
            )
        }

        val noScheme = trimmed.removePrefix("$SCHEME://")
        val parts = noScheme.split("?", limit = 2)
        val pathParts = parts[0].split("/").filter { it.isNotBlank() }

        val host = pathParts.getOrNull(0)
        val pathId = pathParts.getOrNull(1)

        val queryParams = if (parts.size > 1) {
            parts[1].split("&").associate { param ->
                val kv = param.split("=", limit = 2)
                kv[0] to (kv.getOrNull(1) ?: "")
            }
        } else {
            emptyMap()
        }

        return when (host) {
            HOST_BULTEN -> {
                val itemParam = queryParams["item"]
                if (itemParam != null) {
                    OzetDeepLink(
                        rawUri = uriString,
                        hedef = DeepLinkHedef.BILDIRIM_DETAY,
                        bultenId = pathId,
                        bildirimId = itemParam
                    )
                } else {
                    OzetDeepLink(
                        rawUri = uriString,
                        hedef = DeepLinkHedef.BULTEN_DETAY,
                        bultenId = pathId
                    )
                }
            }
            HOST_APP -> {
                OzetDeepLink(
                    rawUri = uriString,
                    hedef = DeepLinkHedef.UYGULAMA_LISTESI,
                    paketAdi = pathId
                )
            }
            else -> OzetDeepLink(rawUri = uriString, hedef = DeepLinkHedef.VARSAYILAN)
        }
    }
}

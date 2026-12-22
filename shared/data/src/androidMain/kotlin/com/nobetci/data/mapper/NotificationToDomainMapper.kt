package com.nobetci.data.mapper

import android.app.Notification
import android.service.notification.StatusBarNotification
import com.nobetci.domain.BildirimOlayi
import com.nobetci.domain.HashUtil

/**
 * Android StatusBarNotification nesnesini BildirimOlayi domain modeline dönüştürür.
 * Gmail, Outlook, WhatsApp gibi uygulamaların InboxStyle ve MessagingStyle bildirim 
 * içeriklerini de eksiksiz çıkaracak şekilde genişletilmiştir.
 */
object NotificationToDomainMapper {
    fun map(
        sbn: StatusBarNotification,
        id: String = generateId(sbn),
    ): Pair<BildirimOlayi, Pair<String, String>> {
        val packageName = sbn.packageName ?: "unknown"
        val extras = sbn.notification.extras

        val titleCharSequence =
            extras.getCharSequence(Notification.EXTRA_TITLE_BIG)
                ?: extras.getCharSequence(Notification.EXTRA_TITLE)
                ?: extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)

        val textCharSequence =
            extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras.getCharSequence(Notification.EXTRA_TEXT)
                ?: extractTextLines(extras)
                ?: extras.getCharSequence(Notification.EXTRA_SUB_TEXT)
                ?: extras.getCharSequence(Notification.EXTRA_SUMMARY_TEXT)

        val rawTitle = titleCharSequence?.toString()?.trim() ?: ""
        val rawBody = textCharSequence?.toString()?.trim() ?: ""

        val baslikHash = HashUtil.hashNotificationContent(rawTitle)
        val govdeHash = HashUtil.hashNotificationContent(rawBody)

        val gonderenHash =
            if (rawTitle.isNotBlank()) {
                HashUtil.sha256(HashUtil.sanitizeText("$packageName:$rawTitle"))
            } else {
                null
            }

        val olay =
            BildirimOlayi(
                id = id,
                paketAdi = packageName,
                baslikHash = baslikHash,
                govdeHash = govdeHash,
                metinUzunlugu = rawTitle.length + rawBody.length,
                zamanDamgasi = sbn.postTime,
                yerelKategori = sbn.notification.category,
                oncelikSeviyesi = sbn.notification.priority,
                gonderenHash = gonderenHash,
                baslik = rawTitle.ifBlank { null },
                govde = rawBody.ifBlank { null },
            )

        return Pair(olay, Pair(rawTitle, rawBody))
    }

    private fun extractTextLines(extras: android.os.Bundle): String? {
        val lines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
        if (!lines.isNullOrEmpty()) {
            return lines.filterNotNull().joinToString(" \n ") { it.toString() }
        }
        return null
    }

    private fun generateId(sbn: StatusBarNotification): String {
        val key = sbn.key
        return if (!key.isNullOrBlank()) {
            "sbn-$key"
        } else {
            "sbn-${sbn.packageName}-${sbn.id}"
        }
    }
}

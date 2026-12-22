package com.nobetci.data.action

import android.app.Notification
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput

/**
 * Ertelenen veya bültene alınan bildirimlerin orijinal aksiyon butonlarını (Notification.Action)
 * koruyarak Nöbetçi tarafından tekrar gösterildiğinde çalışmasını sağlayan yönetici.
 */
object NotificationActionRewriter {
    /**
     * Orijinal Android StatusBarNotification nesnesinden aksiyon butonlarını ayıklar.
     */
    fun extractActions(sbn: StatusBarNotification): List<NotificationCompat.Action> {
        val originalNotification = sbn.notification ?: return emptyList()
        val actionsArray = originalNotification.actions ?: return emptyList()

        return actionsArray.mapNotNull { action ->
            if (action.actionIntent == null || action.title == null) return@mapNotNull null

            val builder =
                NotificationCompat.Action.Builder(
                    action.icon,
                    action.title,
                    action.actionIntent,
                )

            // RemoteInput (Hızlı Yanıt) desteğini de koru
            action.remoteInputs?.forEach { originalRemoteInput ->
                val compatRemoteInput =
                    RemoteInput
                        .Builder(originalRemoteInput.resultKey)
                        .setLabel(originalRemoteInput.label)
                        .setChoices(originalRemoteInput.choices)
                        .setAllowFreeFormInput(originalRemoteInput.allowFreeFormInput)
                        .build()
                builder.addRemoteInput(compatRemoteInput)
            }

            builder.build()
        }
    }

    /**
     * Ertelenmiş bildirimi orijinal aksiyon butonlarını koruyarak yeniden oluşturur.
     */
    fun rebuildDeferredNotification(
        context: Context,
        channelId: String,
        title: String,
        content: String,
        actions: List<NotificationCompat.Action>,
    ): Notification {
        val builder =
            NotificationCompat
                .Builder(context, channelId)
                .setContentTitle(title)
                .setContentText(content)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setAutoCancel(true)

        actions.forEach { action ->
            builder.addAction(action)
        }

        return builder.build()
    }

    /**
     * Orijinal sistem bildirimini durum çubuğundan kaldırır.
     */
    fun cancelOriginalNotification(
        service: NotificationListenerService,
        sbnKey: String,
    ): Boolean =
        try {
            service.cancelNotification(sbnKey)
            true
        } catch (e: Exception) {
            false
        }
}

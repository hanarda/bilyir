package com.nobetci.util

import android.content.Context
import android.content.Intent
import android.provider.Settings

object PermissionUtil {

    /**
     * Kullanıcının Nöbetçi servisine Bildirim Erişim İzni verip vermediğini kontrol eder.
     */
    fun isNotificationAccessGranted(context: Context): Boolean {
        val packageName = context.packageName
        val flat = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        )
        return !flat.isNullOrEmpty() && flat.contains(packageName)
    }

    /**
     * Kullanıcıyı Ayarlar > Bildirim Erişimi sayfasına yönlendiren Intent üretir.
     */
    fun getNotificationAccessSettingsIntent(): Intent {
        return Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}

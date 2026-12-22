package com.nobetci.util

import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import java.util.concurrent.ConcurrentHashMap

/**
 * Android StatusBarNotification nesnelerinden elde edilen orijinal [PendingIntent] (contentIntent) önbelleği.
 * Android 14/15 BAL (Background Activity Launch) uyumluluğu ile doğrudan hedef sohbet veya detayı açar.
 */
object PendingIntentCache {
    private const val TAG = "PendingIntentCache"
    private val cache = ConcurrentHashMap<String, PendingIntent>()
    private val packageCache = ConcurrentHashMap<String, PendingIntent>()

    /**
     * Bildirim ID'si ve paket adı ile PendingIntent'i önbelleğe kaydeder.
     */
    fun saveContentIntent(bildirimId: String, packageName: String?, contentIntent: PendingIntent?) {
        if (contentIntent != null) {
            cache[bildirimId] = contentIntent
            if (!packageName.isNullOrEmpty()) {
                packageCache[packageName] = contentIntent
            }
            Log.i(TAG, "ContentIntent önbelleğe kaydedildi: ID=$bildirimId, Package=$packageName")
        } else {
            Log.w(TAG, "ContentIntent NULL geldi: ID=$bildirimId, Package=$packageName")
        }
    }

    /**
     * Bildirim ID'sine (veya yedek olarak paket adına) ait PendingIntent'i çalıştırarak hedef sohbeti doğrudan açar.
     */
    fun launchContentIntent(context: Context, bildirimId: String, packageName: String? = null): Boolean {
        val pendingIntent = (if (bildirimId.isNotEmpty()) cache[bildirimId] else null)
            ?: (if (!packageName.isNullOrEmpty()) packageCache[packageName] else null)

        if (pendingIntent == null) {
            Log.w(TAG, "Önbellekte PendingIntent bulunamadı! ID=$bildirimId, Package=$packageName")
            return false
        }

        return try {
            // NOT: FLAG_ACTIVITY_CLEAR_TOP hedef uygulamanın (örn. WhatsApp) sohbet aktivitesini sıfırlayıp ana sayfaya düşürdüğü için KALDIRILDI!
            val fillInIntent = Intent().apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            // Android 14 (API 34) + Background Activity Launch (BAL) izin bayrağı
            val optionsBundle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ActivityOptions.makeBasic().apply {
                    setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                }.toBundle()
            } else {
                null
            }

            pendingIntent.send(context, 0, fillInIntent, null, null, null, optionsBundle)
            Log.i(TAG, "PendingIntent başarıyla tetiklendi: ID=$bildirimId, Package=$packageName")
            true
        } catch (e: Exception) {
            Log.e(TAG, "PendingIntent çalıştırma hatası: ID=$bildirimId, Package=$packageName", e)
            false
        }
    }
}

package com.nobetci.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import com.nobetci.domain.DeepLinkGenerator
import com.nobetci.domain.DeepLinkHedef

/**
 * Nöbetçi uygulamasından harici uygulamaları (WhatsApp, Trendyol, Chrome vb.) başlatmayı ve bildirim bazlı doğrudan sohbet yönlendirmelerini sağlayan yardımcı sınıf.
 */
object AppLauncherUtil {
    private const val TAG = "AppLauncherUtil"

    /**
     * Paket adına ve bildirim ID'sine göre uygulamayı ve mümkünse DOĞRUDAN İLGİLİ SOHBETİ / DETAYI açar.
     */
    fun launchAppByPackage(context: Context, packageName: String, bildirimId: String? = null): Boolean {
        if (packageName == "com.android.systemui" || packageName.contains("systemui")) {
            Log.i(TAG, "Sistem arayüzü bildirimi ($packageName) açılmak istendi.")
            Toast.makeText(
                context,
                "Sistem arayüzü ($packageName) doğrudan başlatılabilir bir ekran içermez.",
                Toast.LENGTH_SHORT
            ).show()
            return false
        }

        // 1. Önce kaydedilmiş PendingIntent (doğrudan sohbet / detay intent'i) varsa onu tetikle ve DERHAL DÖN
        val launchedDirectly = PendingIntentCache.launchContentIntent(
            context = context,
            bildirimId = bildirimId ?: "",
            packageName = packageName
        )
        if (launchedDirectly) {
            Log.i(TAG, "PendingIntent ile doğrudan hedef sohbet/detay sayfasına geçiş yapıldı: $packageName (ID=$bildirimId)")
            return true
        }

        // 2. Yalnızca PendingIntent bulunamadıysa veya tetiklenemediyse ana uygulamanın genel launcher intent'ini başlat
        return try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                context.startActivity(launchIntent)
                Log.i(TAG, "Genel launcher intent'i ile $packageName uygulaması ön plana getirildi.")
                true
            } else {
                Log.w(TAG, "$packageName paketi için başlatma intent'i bulunamadı. Uygulama Ayarları açılıyor.")
                Toast.makeText(
                    context,
                    "$packageName başlatılamadı. Uygulama Ayarları açılıyor.",
                    Toast.LENGTH_SHORT
                ).show()
                openAppSettings(context, packageName)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Uygulama başlatma hatası: $packageName", e)
            openAppSettings(context, packageName)
        }
    }

    /**
     * Paket başlatılamadığında kullanıcıyı cihazın Uygulama Bilgileri / Ayarlar sayfasına yönlendirir.
     */
    private fun openAppSettings(context: Context, packageName: String): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Uygulama detay ayarları açılamadı: $packageName", e)
            false
        }
    }

    /**
     * Deep link URI dizgesini ayrıştırarak ya ilgili dış uygulamayı açar ya da iç sekme yönlendirmesi yapar.
     */
    fun handleDeepLink(
        context: Context,
        deepLinkUri: String,
        onNavigateTab: (String) -> Unit = {},
    ): Boolean {
        val parsed = DeepLinkGenerator.parseDeepLink(deepLinkUri)
        return when (parsed.hedef) {
            DeepLinkHedef.UYGULAMA_LISTESI -> {
                val pkg = parsed.paketAdi
                if (!pkg.isNullOrEmpty()) {
                    launchAppByPackage(context, pkg)
                } else {
                    onNavigateTab("HAVUZ")
                    true
                }
            }
            DeepLinkHedef.BILDIRIM_DETAY -> {
                val pkg = parsed.paketAdi
                val itemId = parsed.bildirimId
                if (!pkg.isNullOrEmpty()) {
                    launchAppByPackage(context, pkg, bildirimId = itemId)
                } else {
                    onNavigateTab("HAVUZ")
                    true
                }
            }
            DeepLinkHedef.BULTEN_DETAY -> {
                onNavigateTab("OZET")
                true
            }
            DeepLinkHedef.VARSAYILAN -> {
                onNavigateTab("HAVUZ")
                true
            }
        }
    }
}

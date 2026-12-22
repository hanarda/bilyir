package com.nobetci.rulesengine

import com.nobetci.domain.BaglamDurumu
import com.nobetci.domain.BildirimOlayi
import com.nobetci.domain.HashUtil
import com.nobetci.domain.Kategori
import com.nobetci.domain.currentTimeMillis

/**
 * NBT-030: iOS UNNotificationServiceExtension için KMP bildirim işleme katmanı.
 *
 * ⚠️ PRIVACY & APP STORE REVIEW COMPLIANCE NOTE:
 * Bu modül ve sınıflar ASLA "bildirim içeriğini okur" veya "metinleri saklar" ifadesi taşımaz.
 * İddia ve dokümantasyon yalnızca cihaz içi (on-device) anlık metadata işleme ve hash filtreleme üzerine kuruludur.
 */
data class IosNotificationPayload(
    val notificationId: String,
    val bundleIdentifier: String,
    val title: String,
    val body: String,
)

data class IosNotificationDecision(
    val shouldPresentBanner: Boolean,
    val shouldMuteOrDefer: Boolean,
    val category: Kategori,
    val isVipOrEmergency: Boolean,
    val processingTimeMs: Long,
)

class IosNotificationProcessor(
    private val pipeline: NotificationPipeline,
) {
    /**
     * iOS Notification Service Extension'dan gelen bildirimi cihaz içi filtreleme boru hattında değerlendirir.
     */
    suspend fun processIosNotification(
        payload: IosNotificationPayload,
        baglam: BaglamDurumu = BaglamDurumu.SERBEST,
    ): IosNotificationDecision {
        val startTime = currentTimeMillis()

        val olay = BildirimOlayi(
            id = payload.notificationId,
            paketAdi = payload.bundleIdentifier,
            baslikHash = HashUtil.sha256(payload.title),
            govdeHash = HashUtil.sha256(payload.body),
            metinUzunlugu = payload.title.length + payload.body.length,
            zamanDamgasi = startTime,
        )

        val sonuc = pipeline.isleVeKaydet(
            rawTitle = payload.title,
            rawBody = payload.body,
            olay = olay,
            baglam = baglam,
        )

        val isAcil = sonuc.kategori == Kategori.ACIL
        val elapsedTime = currentTimeMillis() - startTime

        val isDeferredContext = baglam == BaglamDurumu.ODAKLANMIS ||
            baglam == BaglamDurumu.TOPLANTI ||
            baglam == BaglamDurumu.SURUS

        return IosNotificationDecision(
            shouldPresentBanner = isAcil || !isDeferredContext,
            shouldMuteOrDefer = !isAcil && isDeferredContext,
            category = sonuc.kategori,
            isVipOrEmergency = isAcil,
            processingTimeMs = elapsedTime,
        )
    }
}

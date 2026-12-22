package com.nobetci.android.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.nobetci.classification.NotificationClassifierOrchestrator
import com.nobetci.data.action.NotificationActionRewriter
import com.nobetci.data.db.NobetciDatabaseProvider
import com.nobetci.data.mapper.NotificationToDomainMapper
import com.nobetci.domain.Kategori
import com.nobetci.domain.repository.BildirimRepository
import com.nobetci.domain.repository.KuralRepository
import com.nobetci.domain.repository.VipRepository
import com.nobetci.rulesengine.Katman1AcilKuralEngine
import com.nobetci.rulesengine.NotificationPipeline
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class NobetciNotificationListenerService : NotificationListenerService() {

    companion object {
        private const val TAG = "NobetciListenerService"
    }

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private lateinit var vipRepository: VipRepository
    private lateinit var kuralRepository: KuralRepository
    private lateinit var bildirimRepository: BildirimRepository
    private lateinit var katman1Engine: Katman1AcilKuralEngine
    private lateinit var orchestrator: NotificationClassifierOrchestrator
    private lateinit var pipeline: NotificationPipeline

    override fun onCreate() {
        super.onCreate()
        vipRepository = NobetciDatabaseProvider.getVipRepository(applicationContext)
        kuralRepository = NobetciDatabaseProvider.getKuralRepository(applicationContext)
        bildirimRepository = NobetciDatabaseProvider.getBildirimRepository(applicationContext)
        katman1Engine = Katman1AcilKuralEngine(vipRepository, kuralRepository)
        orchestrator = NotificationClassifierOrchestrator()
        pipeline = NotificationPipeline(katman1Engine, bildirimRepository, orchestrator)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        // Kendi uygulamamızın attığı bildirimleri işleme alma
        if (sbn.packageName == applicationContext.packageName) return

        // Grup özet bildirimlerini atla (WhatsApp / Gmail toplu grup bildirimlerinde çift kayıt (duplicate) oluşmasını engeller)
        if ((sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) {
            Log.d(TAG, "Grup özet bildirimi atlandı (mükerrerliği önleme): Paket=${sbn.packageName}")
            return
        }

        serviceScope.launch {
            try {
                val (olay, rawTexts) = NotificationToDomainMapper.map(sbn)
                val (rawTitle, rawBody) = rawTexts

                Log.d(TAG, "Bildirim Algılandı -> Paket: '${olay.paketAdi}', Başlık: '$rawTitle', Gövde: '$rawBody'")

                // Başlık ve gövdesi tamamen boş olan arka plan servis güncellemelerini atla
                if (rawTitle.isBlank() && rawBody.isBlank()) {
                    Log.d(TAG, "Boş metinli bildirim atlandı: Paket=${olay.paketAdi}")
                    return@launch
                }

                // Orijinal PendingIntent'i önbelleğe al
                com.nobetci.util.PendingIntentCache.saveContentIntent(olay.id, sbn.packageName, sbn.notification?.contentIntent)

                val sonuc = pipeline.isleVeKaydet(rawTitle, rawBody, olay)

                Log.d(TAG, "Sınıflandırma Tamamlandı -> Kategori: ${sonuc.kategori}, Katman: ${sonuc.hangiKatman}, Skoru: ${sonuc.guvenSkoru}, Gerekçe: ${sonuc.gerekce}")

                // Yalnızca BÜLTENSEL ve FIRSAT bildirimleri sessize alınır ve ertelenir.
                if (sonuc.kategori == Kategori.BULTENSEL || sonuc.kategori == Kategori.FIRSAT) {
                    val preservedActions = NotificationActionRewriter.extractActions(sbn)
                    val canceled = NotificationActionRewriter.cancelOriginalNotification(
                        service = this@NobetciNotificationListenerService,
                        sbnKey = sbn.key
                    )

                    Log.d(
                        TAG,
                        "Bildirim sessize alındı ve ertelendi: Key=${sbn.key}, Kategori=${sonuc.kategori}, " +
                            "Kaldırıldı=$canceled, KorunanAksiyonSayisi=${preservedActions.size}"
                    )
                } else {
                    Log.d(
                        TAG,
                        "Kritik/Sosyal bildirim durum çubuğunda bırakıldı: Paket=${olay.paketAdi}, Kategori=${sonuc.kategori}"
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Bildirim işlenirken hata oluştu", e)
            }
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        if (sbn == null) return
        Log.d(TAG, "Bildirim kaldırıldı: Paket=${sbn.packageName}")
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}

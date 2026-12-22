package com.nobetci.rulesengine

import com.nobetci.data.repository.InMemoryBildirimRepository
import com.nobetci.data.repository.InMemoryKuralRepository
import com.nobetci.data.repository.InMemoryVipRepository
import com.nobetci.domain.BaglamDurumu
import com.nobetci.domain.Kategori
import com.nobetci.domain.VipKisi
import com.nobetci.domain.VipTip
import kotlinx.coroutines.runBlocking
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IosNotificationProcessorTest {

    private lateinit var vipRepo: InMemoryVipRepository
    private lateinit var kuralRepo: InMemoryKuralRepository
    private lateinit var bildirimRepo: InMemoryBildirimRepository
    private lateinit var processor: IosNotificationProcessor

    @BeforeTest
    fun setup() {
        vipRepo = InMemoryVipRepository()
        kuralRepo = InMemoryKuralRepository()
        bildirimRepo = InMemoryBildirimRepository()

        val katman1Engine = Katman1AcilKuralEngine(vipRepo, kuralRepo)
        val pipeline = NotificationPipeline(katman1Engine, bildirimRepo)

        processor = IosNotificationProcessor(pipeline)
    }

    @Test
    fun testIosVipNotificationPresentsBannerInFocusMode() = runBlocking {
        vipRepo.vipEkle(
            VipKisi(
                id = "vip-ios-1",
                ad = "Banka Güvenlik",
                paketAdiVeyaIdentifier = "com.garanti.mobile",
                tip = VipTip.UYGULAMA,
                eklendigiZaman = 1000L,
                aktifMi = true,
            )
        )

        val payload = IosNotificationPayload(
            notificationId = "ios-evt-1",
            bundleIdentifier = "com.garanti.mobile",
            title = "Garanti BBVA",
            body = "Şüpheli işlem tespiti!",
        )

        val decision = processor.processIosNotification(payload, baglam = BaglamDurumu.ODAKLANMIS)

        assertTrue(decision.shouldPresentBanner)
        assertFalse(decision.shouldMuteOrDefer)
        assertTrue(decision.isVipOrEmergency)
        assertEquals(Kategori.ACIL, decision.category)
    }

    @Test
    fun testIosEmergencyNotificationPresentsBannerInMeetingMode() = runBlocking {
        val payload = IosNotificationPayload(
            notificationId = "ios-evt-2",
            bundleIdentifier = "com.apple.MobileSMS",
            title = "Eş",
            body = "Acil durum fenalaştı hemen polise haber verin!",
        )

        val decision = processor.processIosNotification(payload, baglam = BaglamDurumu.TOPLANTI)

        assertTrue(decision.shouldPresentBanner)
        assertFalse(decision.shouldMuteOrDefer)
        assertTrue(decision.isVipOrEmergency)
        assertEquals(Kategori.ACIL, decision.category)
    }

    @Test
    fun testIosSocialNotificationMutedInFocusMode() = runBlocking {
        val payload = IosNotificationPayload(
            notificationId = "ios-evt-3",
            bundleIdentifier = "net.whatsapp.WhatsApp",
            title = "Ahmet",
            body = "Yarın kahve içelim mi?",
        )

        val decision = processor.processIosNotification(payload, baglam = BaglamDurumu.ODAKLANMIS)

        assertFalse(decision.shouldPresentBanner)
        assertTrue(decision.shouldMuteOrDefer)
        assertFalse(decision.isVipOrEmergency)
    }
}

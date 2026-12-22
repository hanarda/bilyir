package com.nobetci.action

import android.app.Notification
import android.app.PendingIntent
import android.service.notification.StatusBarNotification
import com.nobetci.data.action.NotificationActionRewriter
import org.junit.Test
import org.mockito.Mockito.`when`
import org.mockito.Mockito.mock
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class NotificationActionRewriterTest {

    @Test
    fun testActionExtractionWithMockedNotification() {
        val pendingIntent = mock(PendingIntent::class.java)

        @Suppress("DEPRECATION")
        val action = Notification.Action.Builder(
            0,
            "Onayla",
            pendingIntent
        ).build()

        val notification = mock(Notification::class.java)
        notification.actions = arrayOf(action)

        val sbn = mock(StatusBarNotification::class.java)
        `when`(sbn.notification).thenReturn(notification)

        val extractedActions = NotificationActionRewriter.extractActions(sbn)
        assertNotNull(extractedActions)
        assertEquals(1, extractedActions.size)
        assertEquals("Onayla", extractedActions[0].title)
        assertEquals(pendingIntent, extractedActions[0].actionIntent)
    }
}

package com.nobetci.util

import android.content.Context
import android.provider.Settings
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class PermissionUtilTest {

    @Test
    fun testSettingsIntentAction() {
        val intent = PermissionUtil.getNotificationAccessSettingsIntent()
        assertNotNull(intent)
        assertEquals(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS, intent.action)
    }
}

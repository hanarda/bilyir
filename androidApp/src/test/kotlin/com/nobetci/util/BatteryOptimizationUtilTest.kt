package com.nobetci.util

import android.provider.Settings
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class BatteryOptimizationUtilTest {

    @Test
    fun testRequestBatteryOptimizationIntentAction() {
        // Mocking context with fake package name for unit test intent check
        val context = org.mockito.Mockito.mock(android.content.Context::class.java)
        org.mockito.Mockito.`when`(context.packageName).thenReturn("com.nobetci")

        val intent = BatteryOptimizationUtil.getRequestBatteryOptimizationIntent(context)
        assertNotNull(intent)
        assertEquals(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, intent.action)
        assertEquals("package:com.nobetci", intent.dataString)
    }
}

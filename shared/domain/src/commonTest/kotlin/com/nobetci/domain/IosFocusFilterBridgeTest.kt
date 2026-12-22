package com.nobetci.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class IosFocusFilterBridgeTest {

    @Test
    fun testMapFocusIdentifierToBaglam() {
        assertEquals(
            BaglamDurumu.ODAKLANMIS,
            IosFocusFilterBridge.mapFocusIdentifierToBaglam("com.apple.focus.work")
        )
        assertEquals(
            BaglamDurumu.SURUS,
            IosFocusFilterBridge.mapFocusIdentifierToBaglam("com.apple.focus.driving")
        )
        assertEquals(
            BaglamDurumu.TOPLANTI,
            IosFocusFilterBridge.mapFocusIdentifierToBaglam("com.apple.focus.meeting")
        )
        assertEquals(
            BaglamDurumu.SERBEST,
            IosFocusFilterBridge.mapFocusIdentifierToBaglam(null)
        )
        assertEquals(
            BaglamDurumu.SERBEST,
            IosFocusFilterBridge.mapFocusIdentifierToBaglam("com.apple.focus.work", isEnabled = false)
        )
    }

    @Test
    fun testHandleShortcutRequestBulletinSummary() {
        val request = IosShortcutRequest(actionType = ShortcutActionType.BULLETIN_SUMMARY)
        val response = IosShortcutHandler.handleShortcutRequest(request, currentBaglam = BaglamDurumu.SERBEST)

        assertTrue(response.success)
        assertNotNull(response.deepLinkUri)
        assertEquals("nobetci://bulten/bulten-shortcut", response.deepLinkUri)
    }

    @Test
    fun testHandleShortcutRequestSetBaglam() {
        val request = IosShortcutRequest(
            actionType = ShortcutActionType.SET_BAGLAM,
            targetBaglam = BaglamDurumu.ODAKLANMIS
        )
        val response = IosShortcutHandler.handleShortcutRequest(request, currentBaglam = BaglamDurumu.SERBEST)

        assertTrue(response.success)
        assertEquals(BaglamDurumu.ODAKLANMIS, response.currentBaglam)
    }
}

package com.nobetci.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class DeepLinkGeneratorTest {

    @Test
    fun testBuildAndParseBultenDeepLink() {
        val uri = DeepLinkGenerator.buildBultenDeepLink("bulten-789")
        assertEquals("nobetci://bulten/bulten-789", uri)

        val parsed = DeepLinkGenerator.parseDeepLink(uri)
        assertEquals(DeepLinkHedef.BULTEN_DETAY, parsed.hedef)
        assertEquals("bulten-789", parsed.bultenId)
        assertNull(parsed.bildirimId)
        assertNull(parsed.paketAdi)
    }

    @Test
    fun testBuildAndParseAppDeepLink() {
        val uri = DeepLinkGenerator.buildAppDeepLink("com.whatsapp")
        assertEquals("nobetci://app/com.whatsapp", uri)

        val parsed = DeepLinkGenerator.parseDeepLink(uri)
        assertEquals(DeepLinkHedef.UYGULAMA_LISTESI, parsed.hedef)
        assertEquals("com.whatsapp", parsed.paketAdi)
        assertNull(parsed.bultenId)
    }

    @Test
    fun testBuildAndParseItemDeepLink() {
        val uri = DeepLinkGenerator.buildItemDeepLink("bulten-100", "evt-555")
        assertEquals("nobetci://bulten/bulten-100?item=evt-555", uri)

        val parsed = DeepLinkGenerator.parseDeepLink(uri)
        assertEquals(DeepLinkHedef.BILDIRIM_DETAY, parsed.hedef)
        assertEquals("bulten-100", parsed.bultenId)
        assertEquals("evt-555", parsed.bildirimId)
    }

    @Test
    fun testInvalidSchemeReturnsDefaultTarget() {
        val parsed = DeepLinkGenerator.parseDeepLink("https://google.com")
        assertEquals(DeepLinkHedef.VARSAYILAN, parsed.hedef)
    }
}

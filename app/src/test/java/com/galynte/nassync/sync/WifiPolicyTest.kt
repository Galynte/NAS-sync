package com.galynte.nassync.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WifiPolicyTest {
    @Test
    fun allowsOnlyTheConfiguredSsid() {
        val allowed = WifiPolicy.evaluate("HomeLAN", onWifi = true, currentSsid = "HomeLAN", ssidReadable = true)
        assertEquals(WifiCheck.Allowed, allowed)

        val blocked = WifiPolicy.evaluate("HomeLAN", onWifi = true, currentSsid = "Cafe", ssidReadable = true)
        assertTrue(blocked is WifiCheck.Blocked)
    }

    @Test
    fun blocksMobileDataAndUnreadableSsid() {
        val mobile = WifiPolicy.evaluate("HomeLAN", onWifi = false, currentSsid = null, ssidReadable = true)
        assertTrue(mobile is WifiCheck.Blocked)

        val permission = WifiPolicy.evaluate("HomeLAN", onWifi = true, currentSsid = "HomeLAN", ssidReadable = false)
        assertTrue(permission is WifiCheck.Blocked)
    }

    @Test
    fun normalizeSsidStripsQuotesAndUnknown() {
        assertEquals("HomeLAN", WifiPolicy.normalizeSsid("\"HomeLAN\""))
        assertNull(WifiPolicy.normalizeSsid("<unknown ssid>"))
        assertNull(WifiPolicy.normalizeSsid("\"<unknown ssid>\""))
    }
}

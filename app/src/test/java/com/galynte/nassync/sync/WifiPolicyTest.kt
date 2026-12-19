package com.galynte.nassync.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WifiPolicyTest {
    @Test
    fun allowsSyncOnlyOnWifi() {
        assertEquals(WifiCheck.Allowed, WifiPolicy.evaluate(onWifi = true))
        val blocked = WifiPolicy.evaluate(onWifi = false)
        assertTrue(blocked is WifiCheck.Blocked)
        assertEquals(WifiPolicy.WIFI_REQUIRED, (blocked as WifiCheck.Blocked).reason)
    }
}

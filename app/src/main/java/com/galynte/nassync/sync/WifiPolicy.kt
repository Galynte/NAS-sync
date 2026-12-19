package com.galynte.nassync.sync

sealed class WifiCheck {
    data object Allowed : WifiCheck()
    data class Blocked(val reason: String) : WifiCheck()
}

object WifiPolicy {
    const val WIFI_REQUIRED = "Connect to a local Wi-Fi network to sync."

    fun evaluate(onWifi: Boolean): WifiCheck {
        return if (onWifi) {
            WifiCheck.Allowed
        } else {
            WifiCheck.Blocked(WIFI_REQUIRED)
        }
    }
}

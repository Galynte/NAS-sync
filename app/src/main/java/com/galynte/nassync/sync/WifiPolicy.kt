package com.galynte.nassync.sync

sealed class WifiCheck {
    data object Allowed : WifiCheck()
    data class Blocked(val reason: String) : WifiCheck()
}

object WifiPolicy {
    fun evaluate(
        requiredSsid: String,
        onWifi: Boolean,
        currentSsid: String?,
        ssidReadable: Boolean,
    ): WifiCheck {
        val required = requiredSsid.trim()
        if (required.isEmpty()) {
            return WifiCheck.Blocked("Set the home Wi-Fi name in NAS settings before syncing.")
        }
        if (!ssidReadable) {
            return WifiCheck.Blocked(
                "NAS Sync needs permission to read the Wi-Fi name so it can confirm you are on $required.",
            )
        }
        if (!onWifi) {
            return WifiCheck.Blocked("Connect to Wi-Fi $required to sync. Mobile data is blocked.")
        }
        val current = currentSsid?.trim().orEmpty()
        if (current.isEmpty()) {
            return WifiCheck.Blocked("Could not read the current Wi-Fi name. Reconnect to $required and try again.")
        }
        if (!current.equals(required, ignoreCase = false)) {
            return WifiCheck.Blocked("This phone is on $current. Sync only runs on $required.")
        }
        return WifiCheck.Allowed
    }

    fun normalizeSsid(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        val unquoted = if (trimmed.length >= 2 && trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
            trimmed.substring(1, trimmed.length - 1)
        } else {
            trimmed
        }
        if (unquoted.isBlank() || unquoted == "<unknown ssid>" || unquoted == "0x") return null
        return unquoted
    }
}

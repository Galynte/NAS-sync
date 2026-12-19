package com.galynte.nassync.sync

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat

data class WifiSnapshot(
    val onWifi: Boolean,
    val ssid: String?,
    val ssidReadable: Boolean,
)

class WifiReader(context: Context) {
    private val appContext = context.applicationContext

    fun snapshot(): WifiSnapshot {
        val readable = hasSsidPermission()
        val connectivity = appContext.getSystemService(ConnectivityManager::class.java)
        var onWifi = false
        var ssid: String? = null

        @Suppress("DEPRECATION")
        val networks = connectivity.allNetworks
        for (network in networks) {
            val caps = connectivity.getNetworkCapabilities(network) ?: continue
            if (!caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) continue
            onWifi = true
            if (!readable) continue
            val fromCaps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                (caps.transportInfo as? WifiInfo)?.ssid
            } else {
                null
            }
            ssid = WifiPolicy.normalizeSsid(fromCaps) ?: ssid
        }

        if (readable && ssid == null) {
            val wifi = appContext.getSystemService(WifiManager::class.java)
            @Suppress("DEPRECATION")
            ssid = WifiPolicy.normalizeSsid(wifi.connectionInfo?.ssid)
            if (!onWifi) {
                @Suppress("DEPRECATION")
                onWifi = wifi.isWifiEnabled && wifi.connectionInfo?.networkId != -1
            }
        }

        return WifiSnapshot(onWifi = onWifi, ssid = ssid, ssidReadable = readable)
    }

    fun check(requiredSsid: String): WifiCheck {
        val snapshot = snapshot()
        return WifiPolicy.evaluate(
            requiredSsid = requiredSsid,
            onWifi = snapshot.onWifi,
            currentSsid = snapshot.ssid,
            ssidReadable = snapshot.ssidReadable,
        )
    }

    fun hasSsidPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            granted(Manifest.permission.NEARBY_WIFI_DEVICES) || granted(Manifest.permission.ACCESS_FINE_LOCATION)
        } else {
            granted(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    fun requiredPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.NEARBY_WIFI_DEVICES)
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    private fun granted(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED
    }
}

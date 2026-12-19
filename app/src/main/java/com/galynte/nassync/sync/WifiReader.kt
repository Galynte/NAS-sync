package com.galynte.nassync.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

data class WifiSnapshot(
    val onWifi: Boolean,
)

class WifiReader(context: Context) {
    private val appContext = context.applicationContext

    fun snapshot(): WifiSnapshot {
        val connectivity = appContext.getSystemService(ConnectivityManager::class.java)
        @Suppress("DEPRECATION")
        val networks = connectivity.allNetworks
        val onWifi = networks.any { network ->
            val caps = connectivity.getNetworkCapabilities(network) ?: return@any false
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        }
        return WifiSnapshot(onWifi = onWifi)
    }

    fun check(): WifiCheck = WifiPolicy.evaluate(snapshot().onWifi)
}

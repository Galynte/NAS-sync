package com.galynte.nassync

import android.app.Application
import org.bouncycastle.jce.provider.BouncyCastleProvider
import java.security.Security

class NasSyncApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Android ships a reduced BouncyCastle provider. smbj needs the full one.
        Security.removeProvider(BouncyCastleProvider.PROVIDER_NAME)
        Security.insertProviderAt(BouncyCastleProvider(), 1)
    }
}

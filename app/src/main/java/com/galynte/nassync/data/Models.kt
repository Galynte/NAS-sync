package com.galynte.nassync.data

data class NasSettings(
    val host: String = "",
    val port: Int = 445,
    val share: String = "",
    val username: String = "",
    val domain: String = "",
    val wifiSsid: String = "",
) {
    val isConfigured: Boolean
        get() = host.isNotBlank() && share.isNotBlank() && username.isNotBlank() && wifiSsid.isNotBlank()
}

data class SyncPipeline(
    val id: String,
    val name: String,
    val localTreeUri: String,
    val localFolderLabel: String,
    val remotePath: String,
    val includeSubfolders: Boolean = true,
    val mediaOnly: Boolean = true,
    val skipHidden: Boolean = true,
    val lastRunAtMillis: Long? = null,
    val lastRunSummary: String? = null,
)

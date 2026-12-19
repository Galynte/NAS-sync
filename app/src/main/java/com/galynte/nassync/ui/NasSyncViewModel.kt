package com.galynte.nassync.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.galynte.nassync.data.AppStore
import com.galynte.nassync.data.NasSettings
import com.galynte.nassync.data.SyncPipeline
import com.galynte.nassync.sync.SyncEngine
import com.galynte.nassync.sync.SyncSession
import com.galynte.nassync.sync.WifiCheck
import com.galynte.nassync.sync.WifiReader
import com.galynte.nassync.sync.WifiSnapshot
import com.galynte.nassync.sync.explainSmbFailure
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class HomeState(
    val settings: NasSettings = NasSettings(),
    val hasPassword: Boolean = false,
    val pipelines: List<SyncPipeline> = emptyList(),
    val wifi: WifiSnapshot = WifiSnapshot(onWifi = false),
)

class NasSyncViewModel(application: Application) : AndroidViewModel(application) {
    private val store = AppStore(application)
    private val wifiReader = WifiReader(application)
    private val engine = SyncEngine(application, wifiReader)

    private val mutableHome = MutableStateFlow(HomeState())
    val home: StateFlow<HomeState> = mutableHome.asStateFlow()

    val session = SyncSession.state

    private val mutableMessage = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = mutableMessage.asStateFlow()

    private val mutableTesting = MutableStateFlow(false)
    val testing: StateFlow<Boolean> = mutableTesting.asStateFlow()

    private val mutableAlert = MutableStateFlow<String?>(null)
    val alert: StateFlow<String?> = mutableAlert.asStateFlow()

    init {
        refresh()
        viewModelScope.launch {
            session.collect { state ->
                if (!state.running && (state.finishedMessage != null || state.error != null)) {
                    refresh()
                }
            }
        }
    }

    fun refresh() {
        mutableHome.value = HomeState(
            settings = store.loadSettings(),
            hasPassword = store.hasPassword(),
            pipelines = store.loadPipelines(),
            wifi = wifiReader.snapshot(),
        )
    }

    fun clearMessage() {
        mutableMessage.value = null
    }

    fun showAlert(message: String) {
        mutableAlert.value = message
    }

    fun clearAlert() {
        mutableAlert.value = null
    }

    fun wifiBlockReason(): String? {
        return when (val check = wifiReader.check()) {
            WifiCheck.Allowed -> null
            is WifiCheck.Blocked -> check.reason
        }
    }

    fun saveSettings(settings: NasSettings, password: String?) {
        val problem = validateSettings(settings, password)
        if (problem != null) {
            mutableMessage.value = problem
            return
        }
        store.saveSettings(settings, password?.takeIf { it.isNotEmpty() })
        refresh()
        mutableMessage.value = "NAS settings saved."
    }

    fun testConnection(settings: NasSettings, passwordInput: String) {
        val password = passwordInput.ifEmpty { store.readPassword().orEmpty() }
        val problem = validateSettings(settings, password.ifEmpty { null })
        if (problem != null) {
            mutableMessage.value = problem
            return
        }
        viewModelScope.launch {
            mutableTesting.value = true
            val result = withContext(Dispatchers.IO) {
                runCatching { engine.testConnection(settings, password) }
            }
            mutableTesting.value = false
            result.fold(
                onSuccess = { mutableMessage.value = it },
                onFailure = { error ->
                    val text = explainSmbFailure(error)
                    if (text == com.galynte.nassync.sync.DESTINATION_OFFLINE ||
                        text == com.galynte.nassync.sync.WifiPolicy.WIFI_REQUIRED
                    ) {
                        mutableAlert.value = text
                    } else {
                        mutableMessage.value = text
                    }
                },
            )
        }
    }

    fun savePipeline(pipeline: SyncPipeline) {
        if (pipeline.name.isBlank()) {
            mutableMessage.value = "Give the pipeline a name."
            return
        }
        if (pipeline.localTreeUri.isBlank()) {
            mutableMessage.value = "Choose the folder on this phone."
            return
        }
        val remotePath = try {
            com.galynte.nassync.sync.RemotePath.normalize(pipeline.remotePath)
        } catch (error: IllegalArgumentException) {
            mutableMessage.value = error.message
            return
        }
        store.savePipeline(pipeline.copy(name = pipeline.name.trim(), remotePath = remotePath))
        refresh()
    }

    fun deletePipeline(id: String) {
        store.deletePipeline(id)
        refresh()
    }

    fun pipeline(id: String): SyncPipeline? = store.loadPipelines().firstOrNull { it.id == id }

    fun newPipeline(): SyncPipeline = SyncPipeline(
        id = store.newPipelineId(),
        name = "",
        localTreeUri = "",
        localFolderLabel = "",
        remotePath = "",
    )

    fun folderLabel(uri: Uri): String {
        val segment = uri.lastPathSegment.orEmpty()
        return segment.substringAfterLast(':').ifBlank { segment }.ifBlank { "Selected folder" }
    }

    private fun validateSettings(settings: NasSettings, password: String?): String? {
        if (settings.host.isBlank()) return "Enter the NAS host or IP address."
        if (settings.share.isBlank()) return "Enter the Samba share name."
        if (settings.username.isBlank()) return "Enter the NAS username."
        if (settings.port !in 1..65535) return "Port must be between 1 and 65535."
        val passwordPresent = !password.isNullOrEmpty() || store.hasPassword()
        if (!passwordPresent) return "Enter the NAS password."
        return null
    }
}

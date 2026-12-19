package com.galynte.nassync.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class AppStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val credentials = SecureCredentialStore(context)

    fun loadSettings(): NasSettings = NasSettings(
        host = prefs.getString(KEY_HOST, "").orEmpty(),
        port = prefs.getInt(KEY_PORT, 445),
        share = prefs.getString(KEY_SHARE, "").orEmpty(),
        username = prefs.getString(KEY_USERNAME, "").orEmpty(),
        domain = prefs.getString(KEY_DOMAIN, "").orEmpty(),
        wifiSsid = prefs.getString(KEY_SSID, "").orEmpty(),
    )

    fun saveSettings(settings: NasSettings, password: String?) {
        prefs.edit()
            .putString(KEY_HOST, settings.host.trim())
            .putInt(KEY_PORT, settings.port)
            .putString(KEY_SHARE, settings.share.trim().trim('\\', '/'))
            .putString(KEY_USERNAME, settings.username.trim())
            .putString(KEY_DOMAIN, settings.domain.trim())
            .putString(KEY_SSID, settings.wifiSsid.trim())
            .apply()
        if (password != null) {
            credentials.savePassword(password)
        }
    }

    fun hasPassword(): Boolean = credentials.hasPassword()

    fun readPassword(): String? = credentials.readPassword()

    fun loadPipelines(): List<SyncPipeline> {
        val raw = prefs.getString(KEY_PIPELINES, "[]").orEmpty()
        val array = JSONArray(raw)
        return buildList {
            for (index in 0 until array.length()) {
                add(array.getJSONObject(index).toPipeline())
            }
        }
    }

    fun savePipeline(pipeline: SyncPipeline) {
        val current = loadPipelines().toMutableList()
        val index = current.indexOfFirst { it.id == pipeline.id }
        if (index >= 0) current[index] = pipeline else current.add(pipeline)
        persistPipelines(current)
    }

    fun deletePipeline(id: String) {
        persistPipelines(loadPipelines().filterNot { it.id == id })
    }

    fun newPipelineId(): String = UUID.randomUUID().toString()

    private fun persistPipelines(pipelines: List<SyncPipeline>) {
        val array = JSONArray()
        pipelines.forEach { array.put(it.toJson()) }
        prefs.edit().putString(KEY_PIPELINES, array.toString()).apply()
    }

    private fun JSONObject.toPipeline(): SyncPipeline = SyncPipeline(
        id = getString("id"),
        name = getString("name"),
        localTreeUri = getString("localTreeUri"),
        localFolderLabel = optString("localFolderLabel"),
        remotePath = optString("remotePath"),
        includeSubfolders = optBoolean("includeSubfolders", true),
        mediaOnly = optBoolean("mediaOnly", true),
        skipHidden = optBoolean("skipHidden", true),
        lastRunAtMillis = if (has("lastRunAtMillis") && !isNull("lastRunAtMillis")) getLong("lastRunAtMillis") else null,
        lastRunSummary = if (has("lastRunSummary") && !isNull("lastRunSummary")) getString("lastRunSummary") else null,
    )

    private fun SyncPipeline.toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("localTreeUri", localTreeUri)
        .put("localFolderLabel", localFolderLabel)
        .put("remotePath", remotePath)
        .put("includeSubfolders", includeSubfolders)
        .put("mediaOnly", mediaOnly)
        .put("skipHidden", skipHidden)
        .put("lastRunAtMillis", lastRunAtMillis ?: JSONObject.NULL)
        .put("lastRunSummary", lastRunSummary ?: JSONObject.NULL)

    private companion object {
        const val PREFS = "nas_sync"
        const val KEY_HOST = "host"
        const val KEY_PORT = "port"
        const val KEY_SHARE = "share"
        const val KEY_USERNAME = "username"
        const val KEY_DOMAIN = "domain"
        const val KEY_SSID = "wifi_ssid"
        const val KEY_PIPELINES = "pipelines"
    }
}

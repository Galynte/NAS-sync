package com.galynte.nassync.sync

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.galynte.nassync.MainActivity
import com.galynte.nassync.R
import com.galynte.nassync.data.AppStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Runs only for a sync the user started. It stops as soon as that run ends,
 * so the app does no background work between manual syncs.
 */
class SyncForegroundService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL -> {
                SyncSession.requestCancel()
                if (!SyncSession.state.value.running) stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val pipelineId = intent.getStringExtra(EXTRA_PIPELINE_ID)
                if (pipelineId == null) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                startInForeground("Preparing sync")
                scope.launch { runPipeline(pipelineId) }
            }
            else -> stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun runPipeline(pipelineId: String) {
        val store = AppStore(this)
        val pipeline = store.loadPipelines().firstOrNull { it.id == pipelineId }
        val settings = store.loadSettings()
        val password = store.readPassword()
        if (pipeline == null || password.isNullOrEmpty() || !settings.isConfigured) {
            SyncSession.markFailed("Save NAS settings, a password, and this pipeline before syncing.")
            stopForegroundAndSelf()
            return
        }

        SyncSession.markStarting(pipeline.id, pipeline.name)
        val engine = SyncEngine(this, WifiReader(this))
        try {
            val result = engine.run(
                pipeline = pipeline,
                settings = settings,
                password = password,
                cancelled = { SyncSession.cancelRequested },
                onProgress = { progress ->
                    SyncSession.update(progress)
                    updateNotification(progress)
                },
            )
            store.savePipeline(
                pipeline.copy(
                    lastRunAtMillis = System.currentTimeMillis(),
                    lastRunSummary = result.message,
                ),
            )
            SyncSession.markFinished(result.message)
        } catch (error: Exception) {
            val message = explainSmbFailure(error)
            store.savePipeline(
                pipeline.copy(
                    lastRunAtMillis = System.currentTimeMillis(),
                    lastRunSummary = message,
                ),
            )
            if (error is SyncCancelledException || SyncSession.cancelRequested) {
                SyncSession.markFailed("Sync cancelled.")
            } else {
                SyncSession.markFailed(message)
            }
        } finally {
            stopForegroundAndSelf()
        }
    }

    private fun startInForeground(text: String) {
        ensureChannel()
        val notification = notification(text)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(progress: SyncProgress) {
        val text = if (progress.filesTotal > 0) {
            "${progress.filesDone}/${progress.filesTotal} · ${progress.currentFile.ifBlank { progress.phase }}"
        } else {
            progress.phase
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, notification(text))
    }

    private fun notification(text: String): Notification {
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val cancel = PendingIntent.getService(
            this,
            1,
            Intent(this, SyncForegroundService::class.java).setAction(ACTION_CANCEL),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.sync_notification_title))
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_notification)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(open)
            .addAction(0, "Cancel", cancel)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.sync_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.sync_channel_description)
            setSound(null, null)
        }
        manager.createNotificationChannel(channel)
    }

    private fun stopForegroundAndSelf() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.galynte.nassync.START_SYNC"
        const val ACTION_CANCEL = "com.galynte.nassync.CANCEL_SYNC"
        const val EXTRA_PIPELINE_ID = "pipeline_id"
        private const val CHANNEL_ID = "manual_sync"
        private const val NOTIFICATION_ID = 41

        fun start(context: Context, pipelineId: String) {
            val intent = Intent(context, SyncForegroundService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_PIPELINE_ID, pipelineId)
            context.startForegroundService(intent)
        }

        fun cancel(context: Context) {
            SyncSession.requestCancel()
            context.startService(
                Intent(context, SyncForegroundService::class.java).setAction(ACTION_CANCEL),
            )
        }
    }
}

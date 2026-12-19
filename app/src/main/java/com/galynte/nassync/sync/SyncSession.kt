package com.galynte.nassync.sync

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SyncSessionState(
    val running: Boolean = false,
    val pipelineId: String? = null,
    val pipelineName: String = "",
    val progress: SyncProgress = SyncProgress(phase = "Idle"),
    val finishedMessage: String? = null,
    val error: String? = null,
)

object SyncSession {
    private val mutableState = MutableStateFlow(SyncSessionState())
    val state: StateFlow<SyncSessionState> = mutableState.asStateFlow()

    @Volatile
    var cancelRequested: Boolean = false
        private set

    fun markStarting(pipelineId: String, pipelineName: String) {
        cancelRequested = false
        mutableState.value = SyncSessionState(
            running = true,
            pipelineId = pipelineId,
            pipelineName = pipelineName,
            progress = SyncProgress(phase = "Starting"),
        )
    }

    fun update(progress: SyncProgress) {
        mutableState.value = mutableState.value.copy(progress = progress, error = null)
    }

    fun markFinished(message: String) {
        mutableState.value = mutableState.value.copy(
            running = false,
            finishedMessage = message,
            error = null,
            progress = mutableState.value.progress.copy(phase = "Finished"),
        )
    }

    fun markFailed(message: String) {
        mutableState.value = mutableState.value.copy(
            running = false,
            error = message,
            finishedMessage = null,
        )
    }

    fun requestCancel() {
        cancelRequested = true
    }

    fun clearResult() {
        if (!mutableState.value.running) {
            mutableState.value = SyncSessionState()
        }
    }
}

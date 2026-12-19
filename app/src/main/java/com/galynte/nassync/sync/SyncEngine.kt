package com.galynte.nassync.sync

import android.content.Context
import android.net.Uri
import com.galynte.nassync.data.NasSettings
import com.galynte.nassync.data.SyncPipeline
import java.io.IOException

data class SyncProgress(
    val phase: String,
    val currentFile: String = "",
    val filesDone: Int = 0,
    val filesTotal: Int = 0,
    val uploaded: Int = 0,
    val skipped: Int = 0,
    val failed: Int = 0,
    val bytesUploaded: Long = 0,
)

data class SyncResult(
    val uploaded: Int,
    val skipped: Int,
    val failed: Int,
    val bytesUploaded: Long,
    val cancelled: Boolean,
    val message: String,
)

class SyncEngine(
    private val context: Context,
    private val wifiReader: WifiReader,
    private val scanner: LocalFolderScanner = LocalFolderScanner(context),
) {
    fun run(
        pipeline: SyncPipeline,
        settings: NasSettings,
        password: String,
        cancelled: () -> Boolean,
        onProgress: (SyncProgress) -> Unit,
    ): SyncResult {
        requireWifi()
        onProgress(SyncProgress(phase = "Connecting to the NAS"))

        val treeUri = Uri.parse(pipeline.localTreeUri)
        val persisted = context.contentResolver.persistedUriPermissions.any {
            it.uri == treeUri && it.isReadPermission
        }
        if (!persisted) {
            throw IOException("Folder access expired. Edit the pipeline and pick the folder again.")
        }

        SmbRemote(
            host = settings.host.trim(),
            port = settings.port,
            shareName = settings.share.trim(),
            username = settings.username.trim(),
            password = password,
            domain = settings.domain.trim(),
        ).use { remote ->
            onProgress(SyncProgress(phase = "Scanning ${pipeline.localFolderLabel.ifBlank { "folder" }}"))
            val files = scanner.scan(
                treeUri = treeUri,
                includeSubfolders = pipeline.includeSubfolders,
                mediaOnly = pipeline.mediaOnly,
                skipHidden = pipeline.skipHidden,
            )
            val remoteRoot = RemotePath.normalize(pipeline.remotePath)
            if (remoteRoot.isNotEmpty()) remote.ensureDirectory(remoteRoot)

            var uploaded = 0
            var skipped = 0
            var failed = 0
            var bytesUploaded = 0L
            var lastError: String? = null

            files.forEachIndexed { index, file ->
                if (cancelled()) throw SyncCancelledException()
                if (index == 0 || index % 8 == 0) requireWifi()

                onProgress(
                    SyncProgress(
                        phase = "Uploading",
                        currentFile = file.relativePath,
                        filesDone = index,
                        filesTotal = files.size,
                        uploaded = uploaded,
                        skipped = skipped,
                        failed = failed,
                        bytesUploaded = bytesUploaded,
                    ),
                )

                val destination = RemotePath.join(remoteRoot, file.relativePath)
                try {
                    val remoteStat = remote.stat(destination)
                    val localStat = LocalSnapshot(file.size, file.lastModifiedMillis)
                    if (!UploadPolicy.shouldUpload(localStat, remoteStat)) {
                        skipped++
                    } else {
                        val input = context.contentResolver.openInputStream(file.uri)
                            ?: throw IOException("Could not open ${file.relativePath}")
                        var fileBytes = 0L
                        input.use { stream ->
                            remote.upload(
                                path = destination,
                                input = stream,
                                onBytes = { written ->
                                    fileBytes = written
                                    onProgress(
                                        SyncProgress(
                                            phase = "Uploading",
                                            currentFile = file.relativePath,
                                            filesDone = index,
                                            filesTotal = files.size,
                                            uploaded = uploaded,
                                            skipped = skipped,
                                            failed = failed,
                                            bytesUploaded = bytesUploaded + written,
                                        ),
                                    )
                                },
                                cancelled = cancelled,
                            )
                        }
                        uploaded++
                        bytesUploaded += if (file.size > 0) file.size else fileBytes
                    }
                } catch (cancelledError: SyncCancelledException) {
                    throw cancelledError
                } catch (error: Exception) {
                    if (isDestinationUnreachable(error)) throw DestinationOfflineException(error)
                    failed++
                    lastError = "${file.relativePath}: ${explainSmbFailure(error)}"
                }
            }

            val message = buildString {
                append("Uploaded $uploaded")
                append(", skipped $skipped")
                if (failed > 0) append(", failed $failed")
                append(" of ${files.size} files")
                if (!lastError.isNullOrBlank()) append(". Last error: $lastError")
            }
            onProgress(
                SyncProgress(
                    phase = "Finished",
                    filesDone = files.size,
                    filesTotal = files.size,
                    uploaded = uploaded,
                    skipped = skipped,
                    failed = failed,
                    bytesUploaded = bytesUploaded,
                ),
            )
            return SyncResult(
                uploaded = uploaded,
                skipped = skipped,
                failed = failed,
                bytesUploaded = bytesUploaded,
                cancelled = false,
                message = message,
            )
        }
    }

    fun testConnection(settings: NasSettings, password: String): String {
        requireWifi()
        return SmbRemote(
            host = settings.host.trim(),
            port = settings.port,
            shareName = settings.share.trim(),
            username = settings.username.trim(),
            password = password,
            domain = settings.domain.trim(),
        ).use { it.test() }
    }

    private fun requireWifi() {
        when (val check = wifiReader.check()) {
            WifiCheck.Allowed -> Unit
            is WifiCheck.Blocked -> throw IOException(check.reason)
        }
    }
}

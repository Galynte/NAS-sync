package com.galynte.nassync.sync

data class LocalSnapshot(
    val size: Long,
    val lastModifiedMillis: Long,
)

data class RemoteSnapshot(
    val size: Long,
    val lastModifiedMillis: Long,
)

object UploadPolicy {
    private val mediaExtensions = setOf(
        "jpg", "jpeg", "png", "gif", "webp", "heic", "heif", "bmp", "dng", "tif", "tiff",
        "mp4", "mov", "m4v", "3gp", "mkv", "webm", "avi",
    )

    fun isHidden(name: String): Boolean = name.startsWith(".")

    fun isMedia(name: String, mimeType: String?): Boolean {
        val mime = mimeType?.lowercase().orEmpty()
        if (mime.startsWith("image/") || mime.startsWith("video/")) return true
        val ext = name.substringAfterLast('.', missingDelimiterValue = "").lowercase()
        return ext in mediaExtensions
    }

    fun shouldInclude(
        name: String,
        mimeType: String?,
        mediaOnly: Boolean,
        skipHidden: Boolean,
    ): Boolean {
        if (skipHidden && isHidden(name)) return false
        if (mediaOnly && !isMedia(name, mimeType)) return false
        return true
    }

    /**
     * Upload when the NAS copy is missing, a different size, or older than the phone copy.
     * Same size and a NAS timestamp that is not older means the file is already there.
     */
    fun shouldUpload(local: LocalSnapshot, remote: RemoteSnapshot?): Boolean {
        if (remote == null) return true
        if (local.size != remote.size) return true
        if (local.lastModifiedMillis > 0L && remote.lastModifiedMillis > 0L) {
            return local.lastModifiedMillis > remote.lastModifiedMillis + 2_000L
        }
        return false
    }
}

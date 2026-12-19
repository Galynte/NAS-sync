package com.galynte.nassync.sync

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract

data class LocalFile(
    val uri: Uri,
    val relativePath: String,
    val name: String,
    val size: Long,
    val lastModifiedMillis: Long,
    val mimeType: String?,
)

class LocalFolderScanner(private val context: Context) {
    fun scan(
        treeUri: Uri,
        includeSubfolders: Boolean,
        mediaOnly: Boolean,
        skipHidden: Boolean,
    ): List<LocalFile> {
        val rootId = DocumentsContract.getTreeDocumentId(treeUri)
        val files = mutableListOf<LocalFile>()
        walk(
            treeUri = treeUri,
            documentId = rootId,
            relativeDir = "",
            includeSubfolders = includeSubfolders,
            mediaOnly = mediaOnly,
            skipHidden = skipHidden,
            out = files,
        )
        return files
    }

    private fun walk(
        treeUri: Uri,
        documentId: String,
        relativeDir: String,
        includeSubfolders: Boolean,
        mediaOnly: Boolean,
        skipHidden: Boolean,
        out: MutableList<LocalFile>,
    ) {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, documentId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        )
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
            val sizeIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_SIZE)
            val modifiedIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
            while (cursor.moveToNext()) {
                val childId = cursor.getString(idIndex) ?: continue
                val name = cursor.getString(nameIndex) ?: continue
                val mime = cursor.getString(mimeIndex)
                val relativePath = if (relativeDir.isEmpty()) name else "$relativeDir/$name"
                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                    if (!includeSubfolders) continue
                    if (skipHidden && UploadPolicy.isHidden(name)) continue
                    walk(
                        treeUri = treeUri,
                        documentId = childId,
                        relativeDir = relativePath,
                        includeSubfolders = true,
                        mediaOnly = mediaOnly,
                        skipHidden = skipHidden,
                        out = out,
                    )
                } else if (UploadPolicy.shouldInclude(name, mime, mediaOnly, skipHidden)) {
                    val size = if (cursor.isNull(sizeIndex)) 0L else cursor.getLong(sizeIndex)
                    val modified = if (cursor.isNull(modifiedIndex)) 0L else cursor.getLong(modifiedIndex)
                    out += LocalFile(
                        uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId),
                        relativePath = relativePath,
                        name = name,
                        size = size,
                        lastModifiedMillis = modified,
                        mimeType = mime,
                    )
                }
            }
        } ?: throw IllegalStateException("Could not read the selected folder. Pick it again.")
    }
}

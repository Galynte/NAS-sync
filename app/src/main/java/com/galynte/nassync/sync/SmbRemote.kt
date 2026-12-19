package com.galynte.nassync.sync

import com.hierynomus.msdtyp.AccessMask
import com.hierynomus.msfscc.FileAttributes
import com.hierynomus.mssmb2.SMB2CreateDisposition
import com.hierynomus.mssmb2.SMB2CreateOptions
import com.hierynomus.mssmb2.SMB2ShareAccess
import com.hierynomus.smbj.SMBClient
import com.hierynomus.smbj.SmbConfig
import com.hierynomus.smbj.auth.AuthenticationContext
import com.hierynomus.smbj.connection.Connection
import com.hierynomus.smbj.session.Session
import com.hierynomus.smbj.share.DiskShare
import com.hierynomus.smbj.share.File as SmbFile
import java.io.InputStream
import java.util.EnumSet
import java.util.concurrent.TimeUnit

class SmbRemote(
    private val host: String,
    private val port: Int,
    private val shareName: String,
    private val username: String,
    private val password: String,
    private val domain: String,
) : AutoCloseable {
    private val client: SMBClient
    private val connection: Connection
    private val session: Session
    private val share: DiskShare

    init {
        val config = SmbConfig.builder()
            .withTimeout(8, TimeUnit.SECONDS)
            .withSoTimeout(30, TimeUnit.SECONDS)
            .build()
        var openedClient: SMBClient? = null
        var openedConnection: Connection? = null
        var openedSession: Session? = null
        var openedShare: DiskShare? = null
        try {
            openedClient = SMBClient(config)
            openedConnection = openedClient.connect(host, port)
            val auth = AuthenticationContext(
                username,
                password.toCharArray(),
                domain.ifBlank { null },
            )
            openedSession = openedConnection.authenticate(auth)
            openedShare = openedSession.connectShare(shareName) as DiskShare
        } catch (error: Exception) {
            runCatching { openedShare?.close() }
            runCatching { openedSession?.close() }
            runCatching { openedConnection?.close() }
            runCatching { openedClient?.close() }
            if (isDestinationUnreachable(error)) throw DestinationOfflineException(error)
            throw error
        }
        client = checkNotNull(openedClient)
        connection = checkNotNull(openedConnection)
        session = checkNotNull(openedSession)
        share = checkNotNull(openedShare)
    }

    fun test(): String {
        share.list("")
        return "Connected to \\\\$host\\$shareName"
    }

    fun ensureDirectory(path: String) {
        val normalized = RemotePath.normalize(path)
        if (normalized.isEmpty()) return
        val parts = normalized.split('/')
        var current = ""
        for (part in parts) {
            current = if (current.isEmpty()) part else "$current/$part"
            val smbPath = RemotePath.toSmb(current)
            if (!share.folderExists(smbPath)) {
                share.mkdir(smbPath)
            }
        }
    }

    fun stat(path: String): RemoteSnapshot? {
        val smbPath = RemotePath.toSmb(path)
        if (smbPath.isEmpty() || !share.fileExists(smbPath)) return null
        val info = share.getFileInformation(smbPath)
        val size = info.standardInformation.endOfFile
        val modified = info.basicInformation.lastWriteTime?.toEpochMillis() ?: 0L
        return RemoteSnapshot(size = size, lastModifiedMillis = modified)
    }

    fun upload(path: String, input: InputStream, onBytes: (Long) -> Unit, cancelled: () -> Boolean) {
        val smbPath = RemotePath.toSmb(path)
        val parent = RemotePath.parent(path)
        if (parent.isNotEmpty()) ensureDirectory(parent)

        val file: SmbFile = share.openFile(
            smbPath,
            EnumSet.of(AccessMask.GENERIC_WRITE),
            EnumSet.of(FileAttributes.FILE_ATTRIBUTE_NORMAL),
            SMB2ShareAccess.ALL,
            SMB2CreateDisposition.FILE_OVERWRITE_IF,
            EnumSet.of(SMB2CreateOptions.FILE_NON_DIRECTORY_FILE),
        )
        file.use { opened ->
            opened.outputStream.use { output ->
                val buffer = ByteArray(256 * 1024)
                var written = 0L
                while (true) {
                    if (cancelled()) throw SyncCancelledException()
                    val read = input.read(buffer)
                    if (read < 0) break
                    output.write(buffer, 0, read)
                    written += read
                    onBytes(written)
                }
                output.flush()
            }
        }
    }

    override fun close() {
        runCatching { share.close() }
        runCatching { session.close() }
        runCatching { connection.close() }
        runCatching { client.close() }
    }
}

class SyncCancelledException : Exception("Sync cancelled")

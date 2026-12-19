package com.galynte.nassync.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.util.UUID

/**
 * Exercises the same SMB client the app uses, against a local Samba share.
 * Skipped when that share is not running.
 */
class SmbRemoteLiveTest {
    @Test
    fun uploadsAndSkipsUnchangedFile() {
        assumeTrue(
            "Set NAS_SYNC_LIVE_SMB=1 with the local Samba share running",
            System.getenv("NAS_SYNC_LIVE_SMB") == "1" && shareReachable(),
        )

        val payload = "nas-sync-test".toByteArray()
        val remoteFile = "Photos/Phone/sample-${UUID.randomUUID()}.txt"
        SmbRemote(
            host = "127.0.0.1",
            port = 445,
            shareName = "nasbackup",
            username = "nasuser",
            password = "naspass",
            domain = "",
        ).use { remote ->
            assertEquals("Connected to \\\\127.0.0.1\\nasbackup", remote.test())
            remote.ensureDirectory("Photos/Phone")
            remote.upload(
                path = remoteFile,
                input = ByteArrayInputStream(payload),
                onBytes = {},
                cancelled = { false },
            )
            val stat = remote.stat(remoteFile)
            assertNotNull(stat)
            assertEquals(payload.size.toLong(), stat!!.size)
            assertEquals(
                false,
                UploadPolicy.shouldUpload(
                    LocalSnapshot(payload.size.toLong(), stat.lastModifiedMillis),
                    stat,
                ),
            )
        }
    }

    private fun shareReachable(): Boolean {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress("127.0.0.1", 445), 500)
                true
            }
        } catch (_: Exception) {
            false
        }
    }
}

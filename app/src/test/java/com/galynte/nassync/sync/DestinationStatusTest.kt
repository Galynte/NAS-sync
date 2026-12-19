package com.galynte.nassync.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.ConnectException
import java.net.SocketTimeoutException

class DestinationStatusTest {
    @Test
    fun connectionFailuresAreReportedAsOffline() {
        assertTrue(isDestinationUnreachable(ConnectException("Connection refused")))
        assertTrue(isDestinationUnreachable(SocketTimeoutException("connect timed out")))
        assertEquals(DESTINATION_OFFLINE, explainSmbFailure(ConnectException("failed to connect")))
        assertEquals(
            DESTINATION_OFFLINE,
            explainSmbFailure(DestinationOfflineException(SocketTimeoutException("timeout"))),
        )
    }

    @Test
    fun unreachableHostRaisesOffline() {
        val error = assertThrows(DestinationOfflineException::class.java) {
            SmbRemote(
                host = "127.0.0.1",
                port = 1,
                shareName = "nasbackup",
                username = "nasuser",
                password = "naspass",
                domain = "",
            )
        }
        assertEquals(DESTINATION_OFFLINE, error.message)
    }

    @Test
    fun loginFailuresStayDistinctFromOffline() {
        val error = RuntimeException("STATUS_LOGON_FAILURE")
        assertFalse(isDestinationUnreachable(error))
        assertEquals("The NAS rejected the username or password.", explainSmbFailure(error))
    }
}

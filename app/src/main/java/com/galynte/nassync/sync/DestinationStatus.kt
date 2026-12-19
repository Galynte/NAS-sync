package com.galynte.nassync.sync

import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

const val DESTINATION_OFFLINE = "The sync destination is offline."

class DestinationOfflineException(
    cause: Throwable? = null,
) : IOException(DESTINATION_OFFLINE, cause)

fun isDestinationUnreachable(error: Throwable): Boolean {
    return generateSequence(error) { it.cause }.any { current ->
        current is DestinationOfflineException ||
            current is UnknownHostException ||
            current is ConnectException ||
            current is NoRouteToHostException ||
            current is SocketTimeoutException ||
            (current is SocketException && looksUnreachable(current.message)) ||
            looksUnreachable(current.message)
    }
}

fun explainSmbFailure(error: Throwable): String {
    if (error is SyncCancelledException) return "Sync cancelled."
    if (isDestinationUnreachable(error)) return DESTINATION_OFFLINE

    val text = generateSequence(error) { it.cause }.joinToString(" ") { it.message.orEmpty() }
    return when {
        text.contains("STATUS_LOGON_FAILURE", ignoreCase = true) ||
            text.contains("Authentication failed", ignoreCase = true) ->
            "The NAS rejected the username or password."
        text.contains("STATUS_BAD_NETWORK_NAME", ignoreCase = true) ->
            "The share name was not found on the NAS."
        text.contains("STATUS_ACCESS_DENIED", ignoreCase = true) ->
            "The NAS account cannot write to that share or folder."
        else -> error.message?.takeIf { it.isNotBlank() } ?: "Sync failed."
    }
}

private fun looksUnreachable(message: String?): Boolean {
    val text = message.orEmpty()
    return text.contains("timed out", ignoreCase = true) ||
        text.contains("timeout", ignoreCase = true) ||
        text.contains("Connection refused", ignoreCase = true) ||
        text.contains("failed to connect", ignoreCase = true) ||
        text.contains("Network is unreachable", ignoreCase = true) ||
        text.contains("No route to host", ignoreCase = true) ||
        text.contains("Unable to resolve", ignoreCase = true) ||
        text.contains("Unknown host", ignoreCase = true) ||
        text.contains("ECONNREFUSED", ignoreCase = true) ||
        text.contains("EHOSTUNREACH", ignoreCase = true) ||
        text.contains("ENETUNREACH", ignoreCase = true)
}

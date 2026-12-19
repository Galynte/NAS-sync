package com.galynte.nassync.sync

object RemotePath {
    fun normalize(raw: String): String {
        val parts = raw
            .replace('\\', '/')
            .split('/')
            .map { it.trim() }
            .filter { it.isNotEmpty() && it != "." }
        if (parts.any { it == ".." }) {
            throw IllegalArgumentException("Remote folder cannot contain '..'.")
        }
        return parts.joinToString("/")
    }

    fun join(parent: String, child: String): String {
        val left = normalize(parent)
        val right = normalize(child)
        return when {
            left.isEmpty() -> right
            right.isEmpty() -> left
            else -> "$left/$right"
        }
    }

    fun parent(path: String): String {
        val normalized = normalize(path)
        val index = normalized.lastIndexOf('/')
        return if (index < 0) "" else normalized.substring(0, index)
    }

    fun toSmb(path: String): String = normalize(path).replace('/', '\\')
}

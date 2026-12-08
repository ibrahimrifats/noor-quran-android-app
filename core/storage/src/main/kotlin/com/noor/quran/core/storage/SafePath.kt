package com.noor.quran.core.storage

/**
 * Paths come from the contract and from config files the network sends, so
 * they are checked before touching the disk: no "..", no absolute paths, no
 * backslashes, only the characters our data files use (path traversal guard).
 */
internal object SafePath {
    private val ALLOWED = Regex("^[A-Za-z0-9._-]+(/[A-Za-z0-9._-]+)*$")

    fun check(path: String): String {
        require(ALLOWED.matches(path) && path.split('/').none { it == ".." || it == "." }) {
            "Unsafe storage path: $path"
        }
        return path
    }
}

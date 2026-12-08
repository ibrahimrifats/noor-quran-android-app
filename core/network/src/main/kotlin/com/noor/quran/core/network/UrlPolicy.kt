package com.noor.quran.core.network

import java.net.URI

/**
 * HTTPS only (docs/api/mobile-contract.md rule 4). The one exception is the
 * hosts a debug build lists, to reach the local web app (make dev in the web repo).
 */
public class UrlPolicy(private val cleartextHosts: Set<String> = emptySet()) {
    public fun isAllowed(url: String): Boolean {
        val uri = runCatching { URI(url) }.getOrNull() ?: return false
        return when (uri.scheme?.lowercase()) {
            "https" -> !uri.host.isNullOrEmpty()
            "http" -> uri.host in cleartextHosts
            else -> false
        }
    }
}

public class InsecureUrlException(url: String) : IllegalArgumentException("Refused a non-HTTPS URL: $url")

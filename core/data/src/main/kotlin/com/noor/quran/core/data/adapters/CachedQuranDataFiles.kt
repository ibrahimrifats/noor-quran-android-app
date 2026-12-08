package com.noor.quran.core.data.adapters

import com.noor.quran.core.common.NoorLog
import com.noor.quran.core.data.ports.AppConfigSource
import com.noor.quran.core.data.ports.DataUnavailableException
import com.noor.quran.core.data.ports.QuranDataFiles
import com.noor.quran.core.network.HttpClient
import com.noor.quran.core.network.HttpRequest
import com.noor.quran.core.network.HttpResponse
import com.noor.quran.core.storage.FileStore

/**
 * Static files, offline first (docs/architecture.md "Data and offline"):
 *
 * 1. a reader's download, if they kept this file
 * 2. the cache, if it is younger than [maxAgeMs] (Quran files rarely change)
 * 3. each data host from app-config, in order (ETag, so unchanged = 304)
 * 4. a stale cached copy, so reading works offline however old it is
 *
 * Only then does it fail. Each step is logged with the path, never user data.
 */
public class CachedQuranDataFiles(
    private val config: AppConfigSource,
    private val http: HttpClient,
    private val cache: FileStore,
    private val downloads: FileStore,
    private val maxAgeMs: Long = ONE_DAY_MS,
    private val now: () -> Long = System::currentTimeMillis,
) : QuranDataFiles {
    override suspend fun get(path: String): ByteArray {
        downloads.read(path)?.let { return it.bytes }

        val cached = cache.read(path)
        if (cached != null && now() - cached.savedAtMs < maxAgeMs) return cached.bytes

        var lastFailure: Throwable? = null
        for (base in config.current().dataBaseUrls) {
            when (val response = http.get(HttpRequest("$base/$path", cached?.etag))) {
                is HttpResponse.Ok -> {
                    cache.write(path, response.body, response.etag)
                    return response.body
                }
                HttpResponse.NotModified -> {
                    cached?.let { cache.write(path, it.bytes, it.etag) }
                    return cached?.bytes ?: continue
                }
                is HttpResponse.Failed -> {
                    NoorLog.d(TAG, "$path from $base failed (${response.status})")
                    lastFailure = response.cause
                }
            }
        }

        cached?.let {
            NoorLog.i(TAG, "$path: offline, using the saved copy")
            return it.bytes
        }
        throw DataUnavailableException(path, lastFailure)
    }

    private companion object {
        const val TAG = "Noor/Data"
        const val ONE_DAY_MS = 24L * 60 * 60 * 1000
    }
}

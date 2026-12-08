package com.noor.quran.core.data.adapters

import com.noor.quran.core.common.NoorLog
import com.noor.quran.core.data.contract.AppConfigDto
import com.noor.quran.core.data.contract.ContractJson
import com.noor.quran.core.data.contract.toModel
import com.noor.quran.core.data.ports.AppConfigSource
import com.noor.quran.core.model.AppConfig
import com.noor.quran.core.network.HttpClient
import com.noor.quran.core.network.HttpRequest
import com.noor.quran.core.network.HttpResponse
import com.noor.quran.core.storage.FileStore
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * app-config.json: the last good download, else the copy bundled in the app
 * (src/main/resources/noor/app-config.json). A broken or unexpected file is
 * logged and ignored, so the server can never stop the app from reading.
 */
public class RemoteAppConfigSource(
    private val url: String,
    private val supabaseUrl: String,
    private val http: HttpClient,
    private val cache: FileStore,
    private val bundledJson: String = readResource(BUNDLED),
) : AppConfigSource {
    private val lock = Mutex()
    private var loaded: AppConfig? = null

    override suspend fun current(): AppConfig = lock.withLock {
        loaded ?: (cachedConfig() ?: parse(bundledJson)!!).also { loaded = it }
    }

    override suspend fun refresh(): AppConfig {
        val cached = cache.read(CACHE_PATH)
        val response = http.get(HttpRequest(url, cached?.etag))
        if (response is HttpResponse.Ok) {
            val fresh = parse(response.body.decodeToString())
            if (fresh != null) {
                cache.write(CACHE_PATH, response.body, response.etag)
                lock.withLock { loaded = fresh }
                return fresh
            }
        }
        return current()
    }

    private suspend fun cachedConfig(): AppConfig? = cache.read(CACHE_PATH)?.let { parse(it.bytes.decodeToString()) }

    private fun parse(json: String): AppConfig? = runCatching {
        val dto = ContractJson.decodeFromString<AppConfigDto>(json)
        require(dto.contractVersion == SUPPORTED_CONTRACT) { "contract v${dto.contractVersion}" }
        dto.toModel(supabaseUrl).also { require(it.dataBaseUrls.isNotEmpty() && it.audio.sources.isNotEmpty()) }
    }.onFailure { NoorLog.w(TAG, "Ignoring app-config: ${it.message}") }.getOrNull()

    private companion object {
        const val TAG = "Noor/Config"
        const val BUNDLED = "/noor/app-config.json"
        const val CACHE_PATH = "app-config.json"
        const val SUPPORTED_CONTRACT = 1
    }
}

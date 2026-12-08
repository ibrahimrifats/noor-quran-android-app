package com.noor.quran.core.data

import com.noor.quran.core.data.ports.AppConfigSource
import com.noor.quran.core.model.AppConfig
import com.noor.quran.core.model.AudioConfig
import com.noor.quran.core.network.HttpClient
import com.noor.quran.core.network.HttpRequest
import com.noor.quran.core.network.HttpResponse

internal fun testConfig(vararg dataBaseUrls: String) = AppConfig(
    contractVersion = 1,
    dataBaseUrls = dataBaseUrls.toList(),
    apiBaseUrl = "https://site.test",
    audio = AudioConfig("alafasy-128kbps", listOf("https://audio.test"), 8_000),
    minAppVersion = "1.0.0",
    features = emptyMap(),
)

internal class FixedConfig(private val config: AppConfig) : AppConfigSource {
    override suspend fun current() = config

    override suspend fun refresh() = config
}

/** Answers by URL; records every URL asked for. */
internal class FakeHttp(private val answers: Map<String, HttpResponse>) : HttpClient {
    val requested = mutableListOf<HttpRequest>()

    override suspend fun get(request: HttpRequest): HttpResponse {
        requested += request
        return answers[request.url] ?: HttpResponse.Failed(null)
    }
}

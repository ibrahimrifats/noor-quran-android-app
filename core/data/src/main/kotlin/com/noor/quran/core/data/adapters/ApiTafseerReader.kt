package com.noor.quran.core.data.adapters

import com.noor.quran.core.common.NoorLog
import com.noor.quran.core.data.contract.ContractJson
import com.noor.quran.core.data.ports.AppConfigSource
import com.noor.quran.core.data.ports.DataUnavailableException
import com.noor.quran.core.data.ports.TafseerReader
import com.noor.quran.core.model.Surah
import com.noor.quran.core.model.Tafseer
import com.noor.quran.core.network.HttpClient
import com.noor.quran.core.network.HttpRequest
import com.noor.quran.core.network.HttpResponse
import com.noor.quran.core.storage.FileStore
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString

/**
 * Fetches verified tafseer from `{apiBaseUrl}/api/tafseer/{lang}/{slug}/{ayah}`
 * with offline cache fallback in [FileStore].
 */
public class ApiTafseerReader(
    private val config: AppConfigSource,
    private val http: HttpClient,
    private val cache: FileStore,
) : TafseerReader {
    override suspend fun forAyah(surah: Surah, ayah: Int, languageCode: String): Tafseer? {
        val safeLang = languageCode.lowercase().takeIf { it.all { c -> c in 'a'..'z' } && it.length in 2..3 } ?: "en"
        val cachePath = "tafseer/$safeLang/${surah.number}_$ayah.json"
        val cached = cache.read(cachePath)

        val apiBase = config.current().apiBaseUrl.trimEnd('/')
        val url = "$apiBase/api/tafseer/$safeLang/${surah.slug}/$ayah"

        return when (val response = http.get(HttpRequest(url = url, etag = cached?.etag))) {
            is HttpResponse.Ok -> {
                cache.write(cachePath, response.body, response.etag)
                decode(response.body, ayah)
            }
            HttpResponse.NotModified -> cached?.let { decode(it.bytes, ayah) }
            is HttpResponse.Failed -> {
                if (response.isNotFound) return null
                if (cached != null) {
                    NoorLog.w(TAG, "Serving cached tafseer for ${surah.number}:$ayah after HTTP failure")
                    return decode(cached.bytes, ayah)
                }
                throw DataUnavailableException(cachePath, response.cause)
            }
        }
    }

    private fun decode(bytes: ByteArray, requestedAyah: Int): Tafseer? {
        val dto = ContractJson.decodeFromString<TafseerAyahDto>(bytes.decodeToString())
        if (dto.paragraphs.isEmpty()) return null
        val from = dto.ayahFrom ?: dto.ayahNumber ?: requestedAyah
        val to = dto.ayahTo ?: dto.ayahNumber ?: requestedAyah
        return Tafseer(
            ayahFrom = from,
            ayahTo = to,
            languageCode = dto.languageCode,
            sourceName = dto.sourceName,
            sourceDescription = dto.sourceDescription,
            paragraphs = dto.paragraphs,
        )
    }

    private companion object {
        const val TAG = "Noor/Tafseer"
    }
}

@Serializable
private data class TafseerAyahDto(
    val ayahNumber: Int? = null,
    val ayahFrom: Int? = null,
    val ayahTo: Int? = null,
    val languageCode: String = "en",
    val sourceName: String = "",
    val sourceDescription: String? = null,
    val paragraphs: List<String> = emptyList(),
)

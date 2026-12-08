package com.noor.quran.core.data.adapters

import com.noor.quran.core.data.contract.ContractJson
import com.noor.quran.core.data.contract.SurahIndexDto
import com.noor.quran.core.data.contract.toModel
import com.noor.quran.core.data.ports.SurahCatalog
import com.noor.quran.core.model.Surah

/**
 * The surah list from the copy of quran/surahs.json shipped in the app
 * (src/main/resources/noor/surahs.json, refreshed by `make contract`).
 * The list never changes, so there is no network call at all.
 */
public class BundledSurahCatalog(
    private val json: String = readResource(RESOURCE),
) : SurahCatalog {
    private val surahs: List<Surah> by lazy {
        ContractJson.decodeFromString<SurahIndexDto>(json).surahs.map { it.toModel() }
    }

    override suspend fun list(): List<Surah> = surahs

    override suspend fun find(number: Int): Surah? = surahs.firstOrNull { it.number == number }

    internal companion object {
        const val RESOURCE = "/noor/surahs.json"
    }
}

internal fun readResource(path: String): String =
    checkNotNull(BundledSurahCatalog::class.java.getResourceAsStream(path)) { "Missing bundled resource $path" }
        .use { it.readBytes().decodeToString() }

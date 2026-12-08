package com.noor.quran.core.data

import com.noor.quran.core.data.adapters.CachedQuranDataFiles
import com.noor.quran.core.data.adapters.StaticScriptureReader
import com.noor.quran.core.data.adapters.StaticTranslationCatalog
import com.noor.quran.core.data.contract.ArabicSurahDto
import com.noor.quran.core.data.contract.ContractJson
import com.noor.quran.core.data.contract.TranslationManifestDto
import com.noor.quran.core.data.contract.TranslationSurahDto
import com.noor.quran.core.data.ports.DataUnavailableException
import com.noor.quran.core.data.ports.QuranDataFiles
import com.noor.quran.core.network.HttpResponse
import com.noor.quran.core.storage.InMemoryFileStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.decodeFromString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StaticScriptureReaderTest {
    private val baseUrl = "https://site.test/quran"

    private fun fixtureBytes(path: String): ByteArray =
        checkNotNull(javaClass.getResourceAsStream("/contract/$path")) { "Missing fixture $path" }
            .use { it.readBytes() }

    private fun fixtureHttp(vararg paths: String): FakeHttp = FakeHttp(
        paths.associate { path -> "$baseUrl/$path" to HttpResponse.Ok(fixtureBytes(path), "\"etag\"") },
    )

    private fun dataFiles(http: FakeHttp): CachedQuranDataFiles = CachedQuranDataFiles(
        config = FixedConfig(testConfig(baseUrl)),
        http = http,
        cache = InMemoryFileStore(),
        downloads = InMemoryFileStore(),
    )

    @Test fun surah112MatchesFixturesByteForByteWithFootnotes() = runTest {
        val arabicPath = "arabic/112.json"
        val translationPath = "translations/english_saheeh/112.json"
        val reader = StaticScriptureReader(dataFiles(fixtureHttp(arabicPath, translationPath)))

        val expectedArabic = ContractJson.decodeFromString<ArabicSurahDto>(fixtureBytes(arabicPath).decodeToString())
        val expectedTranslation =
            ContractJson.decodeFromString<TranslationSurahDto>(fixtureBytes(translationPath).decodeToString())

        val result = reader.read(112, "english_saheeh")
        assertNotNull(result)
        result!!

        assertEquals(112, result.surah)
        assertEquals("english_saheeh", result.translationId)
        assertEquals(4, result.ayat.size)

        expectedArabic.ayat.zip(expectedTranslation.ayat).forEachIndexed { index, (arabic, translated) ->
            val actual = result.ayat[index]
            assertEquals(arabic.ayah, actual.ayah)
            assertEquals(arabic.text, actual.arabic)
            assertEquals(translated.text, actual.translation)
            assertEquals(translated.footnotes, actual.footnotes)
        }
        assertNotNull(result.ayat[0].footnotes)
        assertNotNull(result.ayat[1].footnotes)
        assertNull(result.ayat[2].footnotes)
        assertNull(result.ayat[3].footnotes)
    }

    @Test fun unknownTranslationFallsBackToEnglishSaheeh() = runTest {
        val http = fixtureHttp("arabic/112.json", "translations/english_saheeh/112.json")
        val reader = StaticScriptureReader(dataFiles(http))

        val result = reader.read(112, "unknown_translation")
        assertNotNull(result)
        result!!

        assertEquals(112, result.surah)
        assertEquals("english_saheeh", result.translationId)
        assertEquals(4, result.ayat.size)
        assertTrue(result.ayat.first().translation.startsWith("Say,"))
    }

    @Test fun outOfRangeSurahReturnsNullWithoutNetworkCall() = runTest {
        val http = fixtureHttp("arabic/112.json", "translations/english_saheeh/112.json")
        val reader = StaticScriptureReader(dataFiles(http))

        assertNull(reader.read(0, "english_saheeh"))
        assertNull(reader.read(115, "english_saheeh"))
        assertTrue(http.requested.isEmpty())
    }

    @Test fun arabicAndTranslationAreFetchedInParallel() = runTest {
        val arabicStarted = CompletableDeferred<Unit>()
        val translationStarted = CompletableDeferred<Unit>()
        val fixtures = mapOf(
            "arabic/112.json" to fixtureBytes("arabic/112.json"),
            "translations/english_saheeh/112.json" to fixtureBytes("translations/english_saheeh/112.json"),
        )
        val barrierFiles = object : QuranDataFiles {
            override suspend fun get(path: String): ByteArray {
                when (path) {
                    "arabic/112.json" -> {
                        arabicStarted.complete(Unit)
                        translationStarted.await()
                    }
                    "translations/english_saheeh/112.json" -> {
                        translationStarted.complete(Unit)
                        arabicStarted.await()
                    }
                }
                return fixtures[path] ?: throw DataUnavailableException(path)
            }
        }

        val result = StaticScriptureReader(barrierFiles).read(112, "english_saheeh")
        assertNotNull(result)
        assertEquals(4, result!!.ayat.size)
    }

    @Test fun catalogListsManifestInFileOrder() = runTest {
        val manifestBytes = fixtureBytes("manifest.json")
        val expectedIds = ContractJson.decodeFromString<TranslationManifestDto>(manifestBytes.decodeToString())
            .translations
            .map { it.id }

        val catalog = StaticTranslationCatalog(dataFiles(fixtureHttp("manifest.json")))
        val actual = catalog.list()

        assertEquals(expectedIds, actual.map { it.id })
    }

    @Test fun defaultForReturnsLanguageMatchOrEnglishFallback() = runTest {
        val catalog = StaticTranslationCatalog(dataFiles(fixtureHttp("manifest.json")))

        val bengali = catalog.defaultFor("bn")
        assertEquals("bn", bengali.languageCode)
        assertEquals("bengali_rwwad", bengali.id)

        val fallback = catalog.defaultFor("xx")
        assertEquals("english_saheeh", fallback.id)
        assertEquals("en", fallback.languageCode)
    }
}

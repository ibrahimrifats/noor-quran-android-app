package com.noor.quran.core.data

import com.noor.quran.core.data.contract.AppConfigDto
import com.noor.quran.core.data.contract.ArabicSurahDto
import com.noor.quran.core.data.contract.AudioSizesDto
import com.noor.quran.core.data.contract.ContractJson
import com.noor.quran.core.data.contract.GrammarSurahDto
import com.noor.quran.core.data.contract.SurahIndexDto
import com.noor.quran.core.data.contract.TimingsDto
import com.noor.quran.core.data.contract.TranslationManifestDto
import com.noor.quran.core.data.contract.TranslationSurahDto
import com.noor.quran.core.data.contract.WordsManifestDto
import com.noor.quran.core.data.contract.WordsSurahDto
import kotlinx.serialization.decodeFromString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Decodes the real files the web serves (copied from learn-quran-with-ai
 * data/contract/fixtures by `make contract`). When the web changes a format,
 * this test fails here, in CI, instead of on a reader's phone.
 */
class ContractFixturesTest {
    private fun fixture(path: String): String =
        checkNotNull(javaClass.getResourceAsStream("/contract/$path")) { "Missing fixture $path: run make contract" }
            .use { it.readBytes().decodeToString() }

    private inline fun <reified T> decode(path: String): T = ContractJson.decodeFromString<T>(fixture(path))

    @Test fun appConfig() {
        val config = decode<AppConfigDto>("app-config.json")
        assertEquals(1, config.contractVersion)
        assertTrue(config.audio.sources.first().startsWith("https://everyayah.com/"))
    }

    @Test fun surahIndexHas114Surahs() = assertEquals(114, decode<SurahIndexDto>("surahs.json").surahs.size)

    @Test fun translationManifest() = assertTrue(decode<TranslationManifestDto>("manifest.json").translations.any { it.id == "english_saheeh" })

    @Test fun arabic() = assertEquals(7, decode<ArabicSurahDto>("arabic/1.json").ayat.size)

    @Test fun translationWithFootnotes() {
        val surah = decode<TranslationSurahDto>("translations/english_saheeh/112.json")
        assertEquals(4, surah.ayat.size)
        assertTrue(surah.ayat.first().footnotes != null)
    }

    /** IndoPak words line up index for index with the Uthmani words. */
    @Test fun indopakMatchesUthmaniWordCount() {
        val indopak = decode<WordsSurahDto>("arabic-indopak/112.json")
        val uthmani = decode<ArabicSurahDto>("arabic/112.json")
        indopak.ayat.zip(uthmani.ayat).forEach { (words, text) -> assertEquals(text.text.split(' ').size, words.words.size) }
    }

    @Test fun wordsFiles() {
        decode<WordsManifestDto>("words/manifest.json")
        assertEquals(4, decode<WordsSurahDto>("words/transliteration/112.json").ayat.size)
        assertEquals(4, decode<WordsSurahDto>("words/gloss/en/112.json").ayat.size)
        assertEquals(4, decode<GrammarSurahDto>("words/grammar/112.json").ayat.size)
    }

    @Test fun timingsHaveOnePairPerWord() {
        val timings = decode<TimingsDto>("timings/112.json")
        assertEquals(4, timings.ayat.getValue("1").size)
        assertTrue(timings.ayat.values.flatten().all { it.size == 2 && it[0] <= it[1] })
    }

    @Test fun audioSizesCoverEverySurah() = assertEquals(114, decode<AudioSizesDto>("audio-sizes.json").bytes.size)

    @Test fun surahNames() = assertEquals(114, decode<Map<String, String>>("surah-names/en.json").size)
}

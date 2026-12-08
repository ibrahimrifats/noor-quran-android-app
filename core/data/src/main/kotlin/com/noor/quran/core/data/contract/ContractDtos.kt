package com.noor.quran.core.data.contract

import kotlinx.serialization.Serializable

/*
 * The JSON files exactly as the web serves them (docs/api/mobile-contract.md).
 * Kept apart from core:model so a format change touches only this file and
 * ContractMappers.kt; screens never see these types.
 */

@Serializable
internal data class AppConfigDto(
    val contractVersion: Int,
    val data: DataDto,
    val api: ApiDto,
    val audio: AudioDto,
    val minAppVersion: MinAppVersionDto,
    val features: Map<String, Boolean> = emptyMap(),
) {
    @Serializable internal data class DataDto(val baseUrls: List<String>)

    @Serializable internal data class ApiDto(val baseUrl: String)

    @Serializable internal data class AudioDto(val reciter: String, val sources: List<String>, val startTimeoutMs: Long)

    @Serializable internal data class MinAppVersionDto(val ios: String, val android: String)
}

@Serializable
internal data class SurahIndexDto(val version: Int, val surahs: List<SurahDto>)

@Serializable
internal data class SurahDto(
    val number: Int,
    val slug: String,
    val nameTransliterated: String,
    val nameTranslated: String,
    val nameArabic: String,
    val ayahCount: Int,
    val juz: Int,
    val revelationPlace: String,
)

@Serializable
internal data class TranslationManifestDto(val surahCount: Int, val translations: List<TranslationInfoDto>)

@Serializable
internal data class TranslationInfoDto(val id: String, val languageCode: String, val sourceUrl: String, val ayahCount: Int)

@Serializable
internal data class ArabicSurahDto(val surah: Int, val ayat: List<AyahTextDto>) {
    @Serializable internal data class AyahTextDto(val ayah: Int, val text: String)
}

@Serializable
internal data class TranslationSurahDto(val translationId: String, val surah: Int, val ayat: List<TranslatedAyahDto>) {
    @Serializable internal data class TranslatedAyahDto(val ayah: Int, val text: String, val footnotes: String? = null)
}

/** arabic-indopak, words/transliteration and words/gloss share this shape. */
@Serializable
internal data class WordsSurahDto(val surah: Int, val ayat: List<AyahWordsDto>) {
    @Serializable internal data class AyahWordsDto(val ayah: Int, val words: List<String>)
}

@Serializable
internal data class GrammarSurahDto(val surah: Int, val ayat: List<AyahGrammarDto>) {
    @Serializable internal data class AyahGrammarDto(val ayah: Int, val words: List<List<SegmentDto>>)

    @Serializable internal data class SegmentDto(val root: String? = null, val lemma: String? = null, val stem: String? = null)
}

/** "ayat": { "1": [[startMs, endMs], …] } */
@Serializable
internal data class TimingsDto(val reciter: String, val source: String? = null, val ayat: Map<String, List<List<Long>>>)

@Serializable
internal data class AudioSizesDto(val reciter: String, val bytes: List<Long>)

@Serializable
internal data class WordsManifestDto(val glosses: List<GlossDto> = emptyList()) {
    @Serializable internal data class GlossDto(val languageCode: String, val languageName: String? = null, val name: String? = null)
}

@Serializable
internal data class TafseerRangeDto(
    val languageCode: String,
    val sourceName: String,
    val sourceDescription: String? = null,
    val paragraphs: List<String>,
    val ayahFrom: Int,
    val ayahTo: Int,
)

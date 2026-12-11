package com.noor.quran.core.data.adapters

import com.noor.quran.core.common.NoorLog
import com.noor.quran.core.data.contract.ContractJson
import com.noor.quran.core.data.ports.DataUnavailableException
import com.noor.quran.core.data.ports.QuranDataFiles
import com.noor.quran.core.data.ports.WordByWordReader
import com.noor.quran.core.model.AyahGrammar
import com.noor.quran.core.model.AyahWords
import com.noor.quran.core.model.GrammarSegment
import com.noor.quran.core.model.Surah
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString

/**
 * Loads word-by-word transliteration, glosses, and grammar through [QuranDataFiles].
 */
public class StaticWordByWordReader(
    private val files: QuranDataFiles,
) : WordByWordReader {
    override suspend fun glossLanguages(): List<String> {
        return try {
            val bytes = files.get("words/manifest.json")
            val dto = ContractJson.decodeFromString<WordsManifestDto>(bytes.decodeToString())
            dto.glosses.map { it.languageCode }
        } catch (e: DataUnavailableException) {
            NoorLog.w(TAG, "words/manifest.json unavailable", e)
            emptyList()
        }
    }

    override suspend fun words(surah: Int, glossLanguage: String): List<AyahWords> {
        if (surah !in Surah.NUMBERS) return emptyList()
        val safeLang = glossLanguage.takeIf { it.all { ch -> ch in 'a'..'z' } && it.length in 2..3 } ?: "en"

        val (translitDto, glossDto) = coroutineScope {
            val translit = async {
                runCatching {
                    val bytes = files.get("words/transliteration/$surah.json")
                    ContractJson.decodeFromString<WordsListSurahDto>(bytes.decodeToString())
                }.getOrNull()
            }
            val gloss = async {
                runCatching {
                    val bytes = files.get("words/gloss/$safeLang/$surah.json")
                    ContractJson.decodeFromString<WordsListSurahDto>(bytes.decodeToString())
                }.getOrElse {
                    if (safeLang != "en") {
                        runCatching {
                            val bytes = files.get("words/gloss/en/$surah.json")
                            ContractJson.decodeFromString<WordsListSurahDto>(bytes.decodeToString())
                        }.getOrNull()
                    } else {
                        null
                    }
                }
            }
            translit.await() to gloss.await()
        }

        val translitByAyah = translitDto?.ayat?.associate { it.ayah to it.words }.orEmpty()
        val glossByAyah = glossDto?.ayat?.associate { it.ayah to it.words }.orEmpty()
        val ayahNumbers = (translitByAyah.keys + glossByAyah.keys).sorted()
        return ayahNumbers.map { ayah ->
            AyahWords(
                ayah = ayah,
                transliterations = translitByAyah[ayah].orEmpty(),
                glosses = glossByAyah[ayah].orEmpty(),
            )
        }
    }

    override suspend fun grammar(surah: Int): List<AyahGrammar> {
        if (surah !in Surah.NUMBERS) return emptyList()
        val bytes = files.get("words/grammar/$surah.json")
        val dto = ContractJson.decodeFromString<GrammarSurahDto>(bytes.decodeToString())
        return dto.ayat.map { ayahDto ->
            AyahGrammar(
                ayah = ayahDto.ayah,
                words = ayahDto.words.map { segments ->
                    segments.map { seg ->
                        GrammarSegment(root = seg.root, lemma = seg.lemma, stem = seg.stem)
                    }
                },
            )
        }
    }

    private companion object {
        const val TAG = "Noor/WordByWord"
    }
}

@Serializable
private data class WordsManifestDto(
    val glosses: List<GlossEntryDto> = emptyList(),
)

@Serializable
private data class GlossEntryDto(
    val languageCode: String,
)

@Serializable
private data class WordsListSurahDto(
    val surah: Int,
    val ayat: List<WordsListAyahDto>,
)

@Serializable
private data class WordsListAyahDto(
    val ayah: Int,
    val words: List<String>,
)

@Serializable
private data class GrammarSurahDto(
    val surah: Int,
    val ayat: List<GrammarAyahDto>,
)

@Serializable
private data class GrammarAyahDto(
    val ayah: Int,
    val words: List<List<GrammarSegmentDto>>,
)

@Serializable
private data class GrammarSegmentDto(
    val root: String? = null,
    val lemma: String? = null,
    val stem: String = "",
)

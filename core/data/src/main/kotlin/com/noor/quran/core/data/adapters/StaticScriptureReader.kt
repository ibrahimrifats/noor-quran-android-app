package com.noor.quran.core.data.adapters

import com.noor.quran.core.common.NoorLog
import com.noor.quran.core.data.contract.ArabicSurahDto
import com.noor.quran.core.data.contract.ContractJson
import com.noor.quran.core.data.contract.TranslationSurahDto
import com.noor.quran.core.data.ports.DataUnavailableException
import com.noor.quran.core.data.ports.QuranDataFiles
import com.noor.quran.core.data.ports.ScriptureReader
import com.noor.quran.core.model.AyahText
import com.noor.quran.core.model.Surah
import com.noor.quran.core.model.SurahText
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString

/**
 * Reads Uthmani Arabic (`arabic/{n}.json`) and a translation (`translations/{id}/{n}.json`)
 * in parallel through [QuranDataFiles], keeping all text verbatim (INVARIANTS #1).
 */
public class StaticScriptureReader(
    private val files: QuranDataFiles,
) : ScriptureReader {
    override suspend fun read(surah: Int, translationId: String): SurahText? {
        if (surah !in Surah.NUMBERS) return null

        val (arabicBytes, requestedBytes) = coroutineScope {
            val arabic = async { files.get("arabic/$surah.json") }
            val translation = async {
                when {
                    translationId == DEFAULT_TRANSLATION_ID ->
                        files.get("translations/$DEFAULT_TRANSLATION_ID/$surah.json")
                    !isSafeTranslationId(translationId) -> null
                    else -> try {
                        files.get("translations/$translationId/$surah.json")
                    } catch (e: DataUnavailableException) {
                        NoorLog.w(TAG, "Translation '$translationId' unavailable for surah $surah; falling back to $DEFAULT_TRANSLATION_ID", e)
                        null
                    }
                }
            }
            arabic.await() to translation.await()
        }

        val translationBytes = requestedBytes
            ?: files.get("translations/$DEFAULT_TRANSLATION_ID/$surah.json")

        val arabicDto = ContractJson.decodeFromString<ArabicSurahDto>(arabicBytes.decodeToString())
        val translationDto = ContractJson.decodeFromString<TranslationSurahDto>(translationBytes.decodeToString())

        // Map lookup keeps the merge O(n) instead of O(n^2) for long surahs (up to 286 ayat).
        val translationByAyah = translationDto.ayat.associateBy { it.ayah }
        val ayat = arabicDto.ayat.map { arabicAyah ->
            val translated = translationByAyah[arabicAyah.ayah]
            AyahText(
                ayah = arabicAyah.ayah,
                arabic = arabicAyah.text,
                translation = translated?.text ?: "",
                footnotes = translated?.footnotes,
            )
        }

        return SurahText(
            surah = arabicDto.surah,
            translationId = translationDto.translationId,
            ayat = ayat,
        )
    }

    override suspend fun indopakWords(surah: Int): Map<Int, List<String>>? {
        if (surah !in Surah.NUMBERS) return null
        return try {
            val bytes = files.get("arabic-indopak/$surah.json")
            val dto = ContractJson.decodeFromString<IndopakSurahDto>(bytes.decodeToString())
            dto.ayat.associate { it.ayah to it.words }
        } catch (e: DataUnavailableException) {
            NoorLog.w(TAG, "IndoPak script unavailable for surah $surah", e)
            null
        }
    }

    private fun isSafeTranslationId(id: String): Boolean =
        id.isNotEmpty() && id.all { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' || it == '_' || it == '-' }

    public companion object {
        public const val DEFAULT_TRANSLATION_ID: String = "english_saheeh"
        private const val TAG = "Noor/Scripture"
    }
}

@Serializable
private data class IndopakSurahDto(
    val surah: Int,
    val ayat: List<IndopakAyahDto>,
)

@Serializable
private data class IndopakAyahDto(
    val ayah: Int,
    val words: List<String>,
)

package com.noor.quran.core.data.adapters

import com.noor.quran.core.data.contract.ContractJson
import com.noor.quran.core.data.contract.TranslationManifestDto
import com.noor.quran.core.data.ports.QuranDataFiles
import com.noor.quran.core.data.ports.TranslationCatalog
import com.noor.quran.core.model.TranslationInfo
import kotlinx.serialization.decodeFromString

/**
 * Loads the translation catalog from `manifest.json` via [QuranDataFiles],
 * preserving file order and matching the web's default-translation rule.
 */
public class StaticTranslationCatalog(
    private val files: QuranDataFiles,
) : TranslationCatalog {
    override suspend fun list(): List<TranslationInfo> {
        val bytes = files.get(MANIFEST_PATH)
        val manifest = ContractJson.decodeFromString<TranslationManifestDto>(bytes.decodeToString())
        return manifest.translations.map { dto ->
            TranslationInfo(
                id = dto.id,
                languageCode = dto.languageCode,
                sourceUrl = dto.sourceUrl,
                ayahCount = dto.ayahCount,
            )
        }
    }

    override suspend fun defaultFor(languageCode: String): TranslationInfo {
        val translations = list()
        return translations.firstOrNull { it.languageCode == languageCode }
            ?: translations.firstOrNull { it.id == DEFAULT_TRANSLATION_ID }
            ?: error("manifest.json does not contain fallback translation $DEFAULT_TRANSLATION_ID")
    }

    private companion object {
        const val MANIFEST_PATH = "manifest.json"
        const val DEFAULT_TRANSLATION_ID = StaticScriptureReader.DEFAULT_TRANSLATION_ID
    }
}

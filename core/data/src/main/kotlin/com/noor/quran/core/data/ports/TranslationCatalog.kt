package com.noor.quran.core.data.ports

import com.noor.quran.core.model.TranslationInfo

/**
 * Available Quran translations from manifest.json.
 * Same contract role as the catalog methods on the web's TranslationSource
 * (apps/web/src/data/ports/quran-ports.ts).
 */
public interface TranslationCatalog {
    /** All translations from manifest.json, in file order. */
    public suspend fun list(): List<TranslationInfo>

    /** The first translation for [languageCode], else "english_saheeh" (same rule as the web). */
    public suspend fun defaultFor(languageCode: String): TranslationInfo
}

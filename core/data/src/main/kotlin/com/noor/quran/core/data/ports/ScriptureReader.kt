package com.noor.quran.core.data.ports

import com.noor.quran.core.model.SurahText

/**
 * Loads one surah's Arabic (Uthmani) text paired with one translation.
 * Same contract role as the web's ScriptureReader (apps/web/src/data/ports/quran-ports.ts).
 */
public interface ScriptureReader {
    /** Null when [surah] is outside 1..114. Falls back to "english_saheeh" when [translationId] has no file. */
    public suspend fun read(surah: Int, translationId: String): SurahText?
}

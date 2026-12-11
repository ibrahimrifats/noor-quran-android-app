package com.noor.quran.core.data.ports

import com.noor.quran.core.model.Surah
import com.noor.quran.core.model.Tafseer

/**
 * Loads verified scholarly tafseer for an ayah (`mobile-contract.md` §3:
 * `GET /api/tafseer/{lang}/{slug}/{ayah}`). Returns null when none exists yet
 * for that language; throws [DataUnavailableException] when offline and uncached.
 */
public interface TafseerReader {
    public suspend fun forAyah(surah: Surah, ayah: Int, languageCode: String): Tafseer?
}

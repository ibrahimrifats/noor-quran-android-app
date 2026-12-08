package com.noor.quran.core.data.ports

import com.noor.quran.core.model.Surah

/**
 * The 114 surahs. Screens depend on this port, never on where the list comes
 * from. Same contract as the web's SurahCatalog (apps/web/src/data/ports/quran-ports.ts).
 */
public interface SurahCatalog {
    public suspend fun list(): List<Surah>

    /** Null when the number is outside 1..114. */
    public suspend fun find(number: Int): Surah?
}

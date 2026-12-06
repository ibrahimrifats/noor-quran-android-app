package com.noor.quran.data.ports

import com.noor.quran.model.Surah

/**
 * What the UI needs from the surah list. Screens depend on this port, never on where the
 * data comes from (bundled JSON, the web app's CDN, a database). Mirrors the web app's port.
 */
interface SurahCatalog {
    suspend fun list(): List<Surah>

    /** Returns null when the number is outside 1..114. */
    suspend fun find(number: Int): Surah?
}

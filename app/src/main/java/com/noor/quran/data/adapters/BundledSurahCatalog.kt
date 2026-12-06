package com.noor.quran.data.adapters

import com.noor.quran.data.ports.SurahCatalog
import com.noor.quran.model.Surah

/** First adapter: a small built-in list so the app runs offline with no network or files. */
class BundledSurahCatalog(
    private val surahs: List<Surah> = DEFAULT_SURAHS,
) : SurahCatalog {
    override suspend fun list(): List<Surah> = surahs

    override suspend fun find(number: Int): Surah? = surahs.firstOrNull { it.number == number }

    private companion object {
        val DEFAULT_SURAHS = listOf(
            Surah(1, "الفاتحة", "Al-Fatihah", 7),
            Surah(2, "البقرة", "Al-Baqarah", 286),
            Surah(3, "آل عمران", "Ali 'Imran", 200),
            Surah(36, "يس", "Ya-Sin", 83),
            Surah(67, "الملك", "Al-Mulk", 30),
            Surah(112, "الإخلاص", "Al-Ikhlas", 4),
            Surah(113, "الفلق", "Al-Falaq", 5),
            Surah(114, "الناس", "An-Nas", 6),
        )
    }
}

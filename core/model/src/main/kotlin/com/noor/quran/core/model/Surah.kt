package com.noor.quran.core.model

public enum class RevelationPlace { MECCAN, MEDINAN }

/**
 * One surah in the catalog. Data holds codes and numbers; visible labels
 * (translated names, "ayat") come from string resources and surah-names files.
 */
public data class Surah(
    val number: Int,
    val slug: String,
    val nameTransliterated: String,
    /** English meaning; a translated one comes from surah-names/{lang}.json. */
    val nameTranslated: String,
    val nameArabic: String,
    val ayahCount: Int,
    /** The juz the surah starts in. */
    val juz: Int,
    val revelationPlace: RevelationPlace,
) {
    public companion object {
        public const val COUNT: Int = 114
        public val NUMBERS: IntRange = 1..COUNT
    }
}

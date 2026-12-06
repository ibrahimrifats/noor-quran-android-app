package com.noor.quran.model

/** One surah in the catalog. Data holds codes and numbers; visible labels come from resources. */
data class Surah(
    val number: Int,
    val nameArabic: String,
    val nameTransliterated: String,
    val ayahCount: Int,
)

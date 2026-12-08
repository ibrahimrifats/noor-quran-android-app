package com.noor.quran.core.model

/** One surah's Uthmani Arabic text paired with one translation. */
public data class SurahText(
    val surah: Int,
    val translationId: String,
    val ayat: List<AyahText>,
)

/** One ayah's Arabic text and translation, kept verbatim from the source (INVARIANTS #1). */
public data class AyahText(
    val ayah: Int,
    val arabic: String,
    val translation: String,
    val footnotes: String? = null,
)

package com.noor.quran.core.model

/** Uthmani text of one ayah, exactly as served (INVARIANTS #1: never edited). */
public data class ArabicAyah(val ayah: Int, val text: String)

/** One ayah of a translation. */
public data class TranslatedAyah(val ayah: Int, val text: String, val footnotes: String?)

/** One of the 77 translations; [sourceUrl] is its credit link and is always shown. */
public data class TranslationInfo(
    val id: String,
    val languageCode: String,
    val sourceUrl: String,
    val ayahCount: Int,
)

/** When one word is recited, relative to the start of that ayah's audio file. */
public data class WordTiming(val startMs: Long, val endMs: Long)

/** The two ways the Arabic text can be shown. Recitation and search always use Uthmani. */
public enum class ArabicScript { UTHMANI, INDOPAK }

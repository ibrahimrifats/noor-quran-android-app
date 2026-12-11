package com.noor.quran.core.model

/**
 * Verified scholarly commentary for an ayah or range of ayat.
 * Paragraphs are plain text and must never be rendered as HTML (INVARIANTS #1).
 */
public data class Tafseer(
    val ayahFrom: Int,
    val ayahTo: Int,
    val languageCode: String,
    val sourceName: String,
    val sourceDescription: String? = null,
    val paragraphs: List<String>,
)

package com.noor.quran.core.model

/** The three reading/practice modes shared by Home and the reader (iOS `ReaderMode`). */
public enum class ReaderMode(public val rawValue: String) {
    READ("read"),
    AI("ai"),
    MEMORIZE("memorize"),
    ;

    public companion object {
        public fun fromRaw(value: String?): ReaderMode = entries.firstOrNull { it.rawValue == value } ?: READ
    }
}

/** Route payload for opening a surah in a chosen mode. */
public data class ReaderDestination(val surahNumber: Int, val mode: ReaderMode = ReaderMode.READ)

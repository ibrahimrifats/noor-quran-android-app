package com.noor.quran.core.model

/** One ayah's address, e.g. 2:255. Invalid numbers fail at creation, not deep inside a URL. */
public data class AyahRef(val surah: Int, val ayah: Int) {
    init {
        require(surah in Surah.NUMBERS) { "surah must be 1..114, was $surah" }
        require(ayah in 1..MAX_AYAH) { "ayah must be 1..$MAX_AYAH, was $ayah" }
    }

    override fun toString(): String = "$surah:$ayah"

    public companion object {
        /** Al-Baqarah, the longest surah. */
        public const val MAX_AYAH: Int = 286
    }
}

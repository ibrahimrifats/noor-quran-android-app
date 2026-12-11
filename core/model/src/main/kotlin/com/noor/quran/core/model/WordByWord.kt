package com.noor.quran.core.model

/** Per-word transliteration and glosses for one ayah (`words/transliteration` + `words/gloss`). */
public data class AyahWords(
    val ayah: Int,
    val transliterations: List<String>,
    val glosses: List<String>,
) {
    public val joinedTransliteration: String
        get() = transliterations.filter { it.isNotBlank() }.joinToString(" ")
}

/** One word of an ayah with its optional transliteration and meaning (iOS `WordItem`). */
public data class WordItem(
    val index: Int,
    val arabic: String,
    val transliteration: String? = null,
    val gloss: String? = null,
    /** Highlighted: the word being recited, or one with a recitation check. */
    val isMarked: Boolean = false,
)

/** One morphological segment of an Arabic word (`words/grammar/{n}.json`). */
public data class GrammarSegment(
    val root: String? = null,
    val lemma: String? = null,
    val stem: String,
)

/** Per-word grammar segments for one ayah (`words/grammar/{n}.json`). */
public data class AyahGrammar(
    val ayah: Int,
    val words: List<List<GrammarSegment>>,
)

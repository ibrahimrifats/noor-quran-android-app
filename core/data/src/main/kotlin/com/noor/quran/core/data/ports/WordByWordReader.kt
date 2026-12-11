package com.noor.quran.core.data.ports

import com.noor.quran.core.model.AyahGrammar
import com.noor.quran.core.model.AyahWords

/**
 * Word-by-word transliteration, glosses, and morphology grammar
 * (`mobile-contract.md` §2: `words/manifest.json`, `words/transliteration/{n}.json`,
 * `words/gloss/{lang}/{n}.json`, `words/grammar/{n}.json`).
 */
public interface WordByWordReader {
    /** Language codes available for word-by-word glosses. */
    public suspend fun glossLanguages(): List<String>

    /** Per-ayah transliterations and glosses for [surah]. */
    public suspend fun words(surah: Int, glossLanguage: String): List<AyahWords>

    /** Per-ayah morphological segments (root, lemma, stem) for [surah]. */
    public suspend fun grammar(surah: Int): List<AyahGrammar>
}

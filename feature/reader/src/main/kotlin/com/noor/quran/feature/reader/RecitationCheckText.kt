package com.noor.quran.feature.reader

import android.content.res.Resources
import com.noor.quran.core.i18n.R
import com.noor.quran.core.recitation.CheckKind
import com.noor.quran.core.recitation.RecitationCheck

/** The localized sentences a check line is built from (string resources in the app, fakes in tests). */
public interface CheckStrings {
    public fun heardInstead(heard: String, expected: String): String

    public fun notHeard(expected: String): String

    public fun maddHeld(count: Int, allowed: String): String

    public fun qalqalahNotHeard(letter: String): String

    public fun shaddaNotHeard(letter: String): String

    /** Names of the engine's vowel and nasal units 30..36, or null for other ids. */
    public fun soundName(id: Int): String?
}

/** [CheckStrings] read from `core/i18n` resources. */
internal class ResourceCheckStrings(private val res: Resources) : CheckStrings {
    override fun heardInstead(heard: String, expected: String): String =
        res.getString(R.string.tajweedChecks_heardInstead, heard, expected)

    override fun notHeard(expected: String): String = res.getString(R.string.tajweedChecks_notHeard, expected)

    override fun maddHeld(count: Int, allowed: String): String =
        res.getString(R.string.tajweedChecks_maddHeld, count, allowed)

    override fun qalqalahNotHeard(letter: String): String =
        res.getString(R.string.tajweedChecks_qalqalahNotHeard, letter)

    override fun shaddaNotHeard(letter: String): String = res.getString(R.string.tajweedChecks_shaddaNotHeard, letter)

    override fun soundName(id: Int): String? = when (id) {
        30 -> res.getString(R.string.tajweedChecks_sounds_nasal)
        31 -> res.getString(R.string.tajweedChecks_sounds_a)
        32 -> res.getString(R.string.tajweedChecks_sounds_i)
        33 -> res.getString(R.string.tajweedChecks_sounds_u)
        34 -> res.getString(R.string.tajweedChecks_sounds_aa)
        35 -> res.getString(R.string.tajweedChecks_sounds_ii)
        36 -> res.getString(R.string.tajweedChecks_sounds_uu)
        else -> null
    }
}

/**
 * Turns a [RecitationCheck] into a calm, non-judgemental line about what the
 * model heard against what the ayah has (iOS `RecitationCheckText`). No Arabic
 * letters live in code: consonant glyphs come from the engine's [tokens].
 */
public class RecitationCheckText(
    private val tokens: List<String>,
    private val strings: CheckStrings,
) {
    public fun line(check: RecitationCheck): String = when (val kind = check.kind) {
        is CheckKind.HeardAs ->
            if (kind.heard.isNotEmpty() && kind.heard.size >= kind.expected.size) {
                strings.heardInstead(sounds(kind.heard), sounds(kind.expected))
            } else {
                strings.notHeard(sounds(kind.expected))
            }
        is CheckKind.Madd -> strings.maddHeld(kind.count, kind.allowed.joinToString(", "))
        is CheckKind.QalqalahNotHeard -> strings.qalqalahNotHeard(letter(kind.letter))
        is CheckKind.ShaddaNotHeard -> strings.shaddaNotHeard(letter(kind.letter))
    }

    /** Unit ids joined with " + "; blank (0), word bar (1) and foreign (37) are left out. */
    public fun sounds(ids: List<Int>): String = ids.mapNotNull(::sound).joinToString(" + ")

    public fun letter(id: Int): String = sound(id) ?: ""

    private fun sound(id: Int): String? = when (id) {
        in CONSONANTS -> tokens.getOrNull(id)
        else -> strings.soundName(id)
    }

    private companion object {
        val CONSONANTS = 2..29
    }
}

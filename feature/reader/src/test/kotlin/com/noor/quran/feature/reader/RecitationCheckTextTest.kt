package com.noor.quran.feature.reader

import com.noor.quran.core.recitation.CheckCategory
import com.noor.quran.core.recitation.CheckKind
import com.noor.quran.core.recitation.RecitationCheck
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Port of iOS `RecitationCheckTextTests`. */
class RecitationCheckTextTest {
    private val formatter = RecitationCheckText(SAMPLE_TOKENS, EnglishCheckStrings)

    @Test
    fun rendersConsonantAndVowelTokensWithPlusSeparator() {
        assertEquals("q", formatter.letter(22))
        assertEquals("l", formatter.letter(24))
        assertEquals("", formatter.letter(99))

        val parts = formatter.sounds(listOf(13, 31, 30, 34)).split(" + ")
        assertEquals(4, parts.size)
        assertEquals("s", parts[0])
        assertTrue(parts.drop(1).all { it.isNotEmpty() })

        // Blank (0), word bar (1) and foreign (37) are left out.
        assertEquals("q", formatter.sounds(listOf(0, 1, 22, 37)))
    }

    @Test
    fun formatsHeardInsteadForSubstitution() {
        val check = RecitationCheck("cons_sub@0", "cons_sub", CheckCategory.LETTERS, CheckKind.HeardAs(listOf(13, 31), listOf(15, 31)), 0, false)
        val line = formatter.line(check)
        assertTrue(line.contains("ṣ"))
        assertTrue(line.contains("s"))
    }

    @Test
    fun formatsNotHeardForDeletions() {
        val emptyHeard = RecitationCheck("cons_del@1", "cons_del", CheckCategory.LETTERS, CheckKind.HeardAs(listOf(22), emptyList()), 0, false)
        val shorterHeard = RecitationCheck("vowel_del@2", "vowel_del", CheckCategory.HARAKAT, CheckKind.HeardAs(listOf(24, 32), listOf(24)), 1, false)

        assertTrue(formatter.line(emptyHeard).contains("q"))
        assertTrue(formatter.line(shorterHeard).contains("l + "))
    }

    @Test
    fun formatsMaddQalqalahAndShadda() {
        val madd = RecitationCheck("madd@3", "madd", CheckCategory.TAJWEED, CheckKind.Madd(2, listOf(4, 5)), 2, false)
        val qalqalah = RecitationCheck("qalqalah@4", "qalqalah", CheckCategory.TAJWEED, CheckKind.QalqalahNotHeard(22), 1, false)
        val shadda = RecitationCheck("gemination@5", "gemination", CheckCategory.TAJWEED, CheckKind.ShaddaNotHeard(24), 1, false)

        val maddLine = formatter.line(madd)
        assertTrue(maddLine.contains("2"))
        assertTrue(maddLine.contains("4, 5"))
        assertTrue(formatter.line(qalqalah).contains("q"))
        assertTrue(formatter.line(shadda).contains("l"))
    }

    @Test
    fun groupsChecksInCategoryOrder() {
        val groups = groupChecks(SAMPLE_CHECKS.reversed())
        assertEquals(
            listOf(CheckCategory.LETTERS, CheckCategory.HARAKAT, CheckCategory.VOWEL_LENGTH, CheckCategory.TAJWEED),
            groups.map { it.first },
        )
        assertEquals(2, groups.last().second.size)
    }
}

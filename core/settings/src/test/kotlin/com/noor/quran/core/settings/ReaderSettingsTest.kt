package com.noor.quran.core.settings

import com.noor.quran.core.model.AppAppearance
import com.noor.quran.core.model.ArabicScript
import com.noor.quran.core.model.ReaderSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderSettingsTest {
    @Test
    fun defaultsMatchWebPhoneDefaults() {
        val defaults = ReaderSettings.DEFAULT
        assertTrue(defaults.showArabic)
        assertTrue(defaults.showTranslation)
        assertFalse(defaults.showTransliteration)
        assertFalse(defaults.showWordByWord)
        assertNull(defaults.arabicScript)
        assertEquals(24, defaults.effectiveArabicFontSize)
        assertEquals(14, defaults.effectiveTranslationFontSize)
    }

    @Test
    fun roundTripEncodeDecodePreservesAllFieldsAndClampsSizes() {
        val original = ReaderSettings(
            showArabic = true,
            showTranslation = false,
            showTransliteration = true,
            showWordByWord = true,
            translationByLanguage = mapOf("en" to "english_saheeh", "bn" to "bengali_zakaria"),
            wordByWordByLanguage = mapOf("en" to "en"),
            arabicScript = ArabicScript.INDOPAK,
            arabicFontSize = 99,
            translationFontSize = 4,
            appLanguageCode = "bn",
            countryCode = "BD",
            appearance = AppAppearance.DARK,
            hasCompletedOnboarding = true,
            showTajweedChecks = true,
        )

        val decoded = ReaderSettingsCodec.decode(ReaderSettingsCodec.encode(original))
        assertEquals(original.clamped(), decoded)
        assertEquals(56, decoded.arabicFontSize)
        assertEquals(13, decoded.translationFontSize)
    }

    @Test
    fun corruptJsonFallsBackToDefaults() {
        assertEquals(ReaderSettings.DEFAULT, ReaderSettingsCodec.decode("{not valid json"))
        assertEquals(ReaderSettings.DEFAULT, ReaderSettingsCodec.decode(""))
        assertEquals(ReaderSettings.DEFAULT, ReaderSettingsCodec.decode(null))
    }

    @Test
    fun partiallyInvalidJsonFallsBackFieldByField() {
        val raw = """
            {
              "showArabic": "not-a-bool",
              "showTransliteration": true,
              "arabicScript": "indopak",
              "arabicFontSize": 100,
              "translationFontSize": "bad"
            }
        """.trimIndent()

        val decoded = ReaderSettingsCodec.decode(raw)
        assertTrue(decoded.showArabic) // bad type -> default true
        assertTrue(decoded.showTransliteration) // valid -> preserved
        assertEquals(ArabicScript.INDOPAK, decoded.arabicScript)
        assertEquals(56, decoded.arabicFontSize) // clamped
        assertNull(decoded.translationFontSize) // bad type -> default null
    }

    @Test
    fun inMemoryStoreUpdatesAndClamps() = runTest {
        val store = InMemorySettingsStore()
        store.update {
            it.copy(
                arabicScript = ArabicScript.INDOPAK,
                arabicFontSize = 8,
                translationFontSize = 40,
                translationByLanguage = mapOf("en" to "english_saheeh"),
            )
        }

        val current = store.settings.first()
        assertEquals(ArabicScript.INDOPAK, current.arabicScript)
        assertEquals(20, current.arabicFontSize)
        assertEquals(26, current.translationFontSize)
        assertEquals("english_saheeh", current.translationId("en"))
    }
}

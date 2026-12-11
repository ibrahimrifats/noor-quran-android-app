package com.noor.quran.feature.onboarding

import com.noor.quran.core.model.ArabicLevel
import com.noor.quran.core.model.ArabicScript
import com.noor.quran.core.model.ReminderPlan
import com.noor.quran.core.model.TranslationInfo
import com.noor.quran.feature.onboarding.steps.translationGroups
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingFlowTest {
    private fun answers(reminders: ReminderPlan = ReminderPlan(dailyReminderOn = true, verseOfDayOn = true)) =
        OnboardingAnswers(language = "en", country = "BD", script = ArabicScript.UTHMANI, reminders = reminders)

    private val fresh = OnboardingFlow.Context(canAskNotifications = true, isSignedIn = false)

    @Test
    fun progressCountsElevenQuestionScreens() {
        assertNull(OnboardingStep.WELCOME.progressIndex)
        assertEquals(1, OnboardingStep.LANGUAGE.progressIndex)
        assertEquals(11, OnboardingStep.SYNC.progressIndex)
        assertNull(OnboardingStep.DONE.progressIndex)
    }

    @Test
    fun walksEveryScreenWhenNothingIsSkipped() {
        var step = OnboardingStep.WELCOME
        val seen = mutableListOf(step)
        while (true) {
            step = OnboardingFlow.next(step, answers(), fresh) ?: break
            seen += step
        }
        assertEquals(OnboardingStep.entries, seen)
    }

    @Test
    fun skipsNotificationsWhenNoReminderIsOn() {
        assertEquals(OnboardingStep.MIC, OnboardingFlow.next(OnboardingStep.DAILY, answers(ReminderPlan()), fresh))
    }

    @Test
    fun skipsNotificationsWhenAlreadyAnswered() {
        val asked = OnboardingFlow.Context(canAskNotifications = false, isSignedIn = false)
        assertEquals(OnboardingStep.MIC, OnboardingFlow.next(OnboardingStep.DAILY, answers(), asked))
    }

    @Test
    fun skipsSyncWhenSignedIn() {
        val signedIn = OnboardingFlow.Context(canAskNotifications = true, isSignedIn = true)
        assertEquals(OnboardingStep.DONE, OnboardingFlow.next(OnboardingStep.MODEL, answers(), signedIn))
        assertNull(OnboardingFlow.next(OnboardingStep.DONE, answers(), signedIn))
    }

    @Test
    fun learnersGetReadingHelp() {
        assertTrue(OnboardingFlow.wantsReadingHelp(ArabicLevel.STARTING))
        assertTrue(OnboardingFlow.wantsReadingHelp(ArabicLevel.SLOW))
        assertFalse(OnboardingFlow.wantsReadingHelp(ArabicLevel.FLUENT))
        assertFalse(OnboardingFlow.wantsReadingHelp(ArabicLevel.HAFIZ))
    }

    @Test
    fun previewDropsAyahMarkers() {
        assertEquals(4, OnboardingFlow.previewWords("بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ ١").size)
    }

    @Test
    fun namesTranslationsAndFlags() {
        assertEquals("Saheeh", OnboardingFlow.translationName("english_saheeh"))
        assertEquals("Diyanet Isleri", OnboardingFlow.translationName("turkish_diyanet_isleri"))
        assertEquals("🇧🇩", OnboardingFlow.flag("bd"))
    }

    @Test
    fun offersTheSevenLanguagesNamedInThemselves() {
        val languages = OnboardingLocales.languages("en")
        assertEquals(listOf("en", "ar", "tr", "es", "ja", "id", "zh"), languages.map { it.code })
        assertEquals("Türkçe", languages.first { it.code == "tr" }.nativeName)
        assertEquals("Turkish", languages.first { it.code == "tr" }.localizedName)
    }

    @Test
    fun countriesAreNamedSortedAndSearchable() {
        val all = OnboardingLocales.countries("en")
        assertTrue(all.size > 200)
        assertEquals(all.map { it.name }.sortedWith(java.text.Collator.getInstance(java.util.Locale.ENGLISH)), all.map { it.name })
        assertEquals(listOf("BD"), OnboardingLocales.filterCountries(all, "  bangla ").map { it.code })
        assertTrue(OnboardingLocales.filterCountries(all, "tr").any { it.code == "TR" })
    }

    @Test
    fun translationGroupsPutTheReaderLanguageFirst() {
        val all = listOf(
            TranslationInfo("english_saheeh", "en", "", 1),
            TranslationInfo("turkish_diyanet", "tr", "", 1),
            TranslationInfo("arabic_moyassar", "ar", "", 1),
        )
        assertEquals(listOf("en", "ar", "tr"), translationGroups(all, "en", "").map { it.code })
        assertEquals("tr", translationGroups(all, "tr", "").first().code)
        assertEquals(listOf("english_saheeh"), translationGroups(all, "en", "saheeh").flatMap { g -> g.items.map { it.id } })
    }
}

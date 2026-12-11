package com.noor.quran.feature.onboarding

import com.noor.quran.core.model.ArabicLevel
import com.noor.quran.core.model.ArabicScript
import com.noor.quran.core.model.ReadingGoal
import com.noor.quran.core.model.TranslationInfo

/** Sample state for `@Preview`s only; never real ports or Quran data. */
internal object OnboardingPreviewData {
    fun state(step: OnboardingStep): OnboardingUiState = OnboardingUiState(
        step = step,
        canGoBack = step != OnboardingStep.WELCOME,
        answers = OnboardingAnswers(
            language = "en",
            country = "BD",
            script = ArabicScript.UTHMANI,
            goals = setOf(ReadingGoal.DAILY, ReadingGoal.RECITE),
            level = ArabicLevel.SLOW,
            translationId = "english_saheeh",
            showWordByWord = true,
            showTransliteration = true,
        ),
        detectedCountry = "BD",
        countries = OnboardingLocales.countries("en").take(12),
        translations = listOf(TranslationInfo("english_saheeh", "en", "", 6236)),
    )
}

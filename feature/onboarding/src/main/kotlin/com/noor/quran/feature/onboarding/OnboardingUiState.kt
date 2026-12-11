package com.noor.quran.feature.onboarding

import com.noor.quran.core.model.ArabicLevel
import com.noor.quran.core.model.ArabicScript
import com.noor.quran.core.model.ReaderGreeting
import com.noor.quran.core.model.ReadingGoal
import com.noor.quran.core.model.TranslationInfo

/** One word of the 1:1 preview on the reading-view step. */
data class PreviewWord(
    val id: Int,
    val arabic: String,
    val gloss: String?,
    val transliteration: String?,
)

/** Why a sign-in did not finish; the screen maps it to a string resource. */
enum class SignInError { NOT_CONFIGURED, FAILED }

/** Everything the onboarding screens draw. Immutable; the view model replaces it. */
data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.WELCOME,
    /** Direction of the last move, for the slide transition. */
    val movedForward: Boolean = true,
    val canGoBack: Boolean = false,
    val answers: OnboardingAnswers,
    val detectedCountry: String? = null,
    val countryQuery: String = "",
    /** Countries named in the UI language, filtered by [countryQuery]. */
    val countries: List<CountryOption> = emptyList(),
    val translations: List<TranslationInfo> = emptyList(),
    val previewWords: List<PreviewWord> = emptyList(),
    val previewTranslation: String = "",
    /** Sign-in can be offered (AuthSession.isAvailable). */
    val isSignInAvailable: Boolean = false,
    val isSigningIn: Boolean = false,
    val signInError: SignInError? = null,
    /** The notification prompt is on screen; the step's buttons wait for it. */
    val isAskingNotifications: Boolean = false,
    val isFinishing: Boolean = false,
    /** Bumped to rebuild every screen after the UI language changes. */
    val languageRevision: Int = 0,
) {
    val languages: List<LanguageOption>
        get() = OnboardingLocales.languages(answers.language)

    /** "English · Saheeh", or empty before a translation is known. */
    val translationLabel: String
        get() {
            val id = answers.translationId ?: return ""
            val language = translations.firstOrNull { it.id == id }?.languageCode ?: answers.language
            val name = OnboardingLocales.languageName(language, answers.language)
            return "$name · ${OnboardingFlow.translationName(id)}"
        }

    val reminderTimeText: String
        get() = OnboardingLocales.timeText(answers.reminders.hour, answers.reminders.minute, answers.language)

    fun countryName(code: String): String = OnboardingLocales.countryName(code, answers.language)
}

/**
 * What the steps can ask for. The view model implements it; previews pass a
 * no-op object, so step composables never need a real view model.
 */
interface OnboardingActions {
    fun goNext() {}
    fun goBack() {}
    fun selectLanguage(code: String) {}
    fun setCountryQuery(query: String) {}
    fun selectCountry(code: String) {}
    fun setFirstName(name: String) {}
    fun selectGreeting(greeting: ReaderGreeting) {}
    fun toggleGoal(goal: ReadingGoal) {}
    fun selectLevel(level: ArabicLevel) {}
    fun setScript(script: ArabicScript) {}
    fun setTranslation(id: String) {}
    fun setWordByWord(on: Boolean) {}
    fun setTransliteration(on: Boolean) {}
    fun setDailyMinutes(minutes: Int) {}
    fun setDailyReminder(on: Boolean) {}
    fun setVerseOfDay(on: Boolean) {}
    fun setReminderTime(hour: Int, minute: Int) {}
    fun notificationPromptShown() {}
    fun onNotificationPermissionResult(granted: Boolean) {}
    fun skipNotifications() {}
    fun signInWithGoogle() {}
    fun finish(exit: OnboardingExit, onDone: (OnboardingExit) -> Unit) {}
}

/** The no-op actions previews use. */
internal object PreviewOnboardingActions : OnboardingActions

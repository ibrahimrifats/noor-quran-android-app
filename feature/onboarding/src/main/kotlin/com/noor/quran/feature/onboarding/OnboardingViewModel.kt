package com.noor.quran.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noor.quran.core.data.ports.ActivityStore
import com.noor.quran.core.data.ports.AuthSession
import com.noor.quran.core.data.ports.GlossLanguageResolver
import com.noor.quran.core.data.ports.ReaderProfileStore
import com.noor.quran.core.data.ports.ReminderAuthorization
import com.noor.quran.core.data.ports.ReminderScheduler
import com.noor.quran.core.data.ports.ScriptureReader
import com.noor.quran.core.data.ports.TranslationCatalog
import com.noor.quran.core.data.ports.WordByWordReader
import com.noor.quran.core.i18n.LocaleDefaults
import com.noor.quran.core.model.ArabicLevel
import com.noor.quran.core.model.ArabicScript
import com.noor.quran.core.model.ReaderGreeting
import com.noor.quran.core.model.ReaderProfile
import com.noor.quran.core.model.ReadingGoal
import com.noor.quran.core.settings.SettingsStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The 13-step onboarding (iOS `OnboardingViewModel`). Answers stay in memory
 * until [finish], except the UI language, which is written at once so the
 * app root re-applies the locale (and right-to-left layout).
 *
 * @param initialLanguageCode the active UI language.
 * @param deviceRegion the device's ISO 3166 region, shown first on the country step.
 */
class OnboardingViewModel(
    private val settings: SettingsStore,
    private val auth: AuthSession,
    private val activity: ActivityStore,
    private val profiles: ReaderProfileStore,
    private val reminders: ReminderScheduler,
    private val translations: TranslationCatalog,
    private val scripture: ScriptureReader,
    private val wordByWord: WordByWordReader,
    initialLanguageCode: String,
    deviceRegion: String?,
) : ViewModel(), OnboardingActions {
    private val detectedCountry = deviceRegion?.uppercase()?.takeIf { it.length == 2 && it.all(Char::isLetter) }
    private val history = ArrayDeque<OnboardingStep>()
    private var context = OnboardingFlow.Context(canAskNotifications = true, isSignedIn = false)
    private val countriesByLanguage = mutableMapOf<String, List<CountryOption>>()
    private var previewJob: Job? = null

    private val _state = MutableStateFlow(
        OnboardingUiState(
            answers = OnboardingAnswers(
                language = initialLanguageCode,
                country = detectedCountry.orEmpty(),
                script = LocaleDefaults.arabicScript(initialLanguageCode),
            ),
            detectedCountry = detectedCountry,
            isSignInAvailable = auth.isAvailable,
        ),
    )
    val state: StateFlow<OnboardingUiState> = _state.asStateFlow()

    init {
        refreshCountries()
        viewModelScope.launch { start() }
    }

    /** Reads what the screens need up front: sign-in and notification state, and the translations. */
    private suspend fun start() {
        context = context.copy(isSignedIn = auth.user.value != null)
        val authorization = attempt { reminders.authorization() } ?: ReminderAuthorization.NOT_DETERMINED
        context = context.copy(canAskNotifications = authorization == ReminderAuthorization.NOT_DETERMINED)
        loadTranslations()
    }

    // Navigation

    override fun goNext() {
        val current = _state.value
        val next = OnboardingFlow.next(current.step, current.answers, context) ?: return
        history.addLast(current.step)
        _state.update { it.copy(step = next, movedForward = true, canGoBack = canGoBack(next)) }
        if (next == OnboardingStep.STYLE) refreshPreview()
    }

    override fun goBack() {
        val previous = history.removeLastOrNull() ?: return
        _state.update { it.copy(step = previous, movedForward = false, canGoBack = canGoBack(previous)) }
    }

    private fun canGoBack(step: OnboardingStep) = history.isNotEmpty() && step != OnboardingStep.DONE

    // Language and country

    override fun selectLanguage(code: String) {
        if (code == _state.value.answers.language) return
        _state.update {
            it.copy(
                answers = it.answers.copy(
                    language = code,
                    script = LocaleDefaults.arabicScript(code),
                    translationId = null,
                ),
                languageRevision = it.languageRevision + 1,
            )
        }
        refreshCountries()
        viewModelScope.launch {
            attempt { settings.update { it.copy(appLanguageCode = code) } }
            loadTranslations()
        }
    }

    override fun setCountryQuery(query: String) {
        _state.update { it.copy(countryQuery = query) }
        refreshCountries()
    }

    override fun selectCountry(code: String) = updateAnswers { it.copy(country = code) }

    /** Built once per language, then only filtered. */
    private fun refreshCountries() {
        val language = _state.value.answers.language
        val all = countriesByLanguage.getOrPut(language) { OnboardingLocales.countries(language) }
        _state.update { it.copy(countries = OnboardingLocales.filterCountries(all, it.countryQuery)) }
    }

    // About, goals, level

    override fun setFirstName(name: String) = updateAnswers { it.copy(firstName = capName(name)) }

    override fun selectGreeting(greeting: ReaderGreeting) = updateAnswers { it.copy(greeting = greeting) }

    override fun toggleGoal(goal: ReadingGoal) = updateAnswers {
        it.copy(goals = if (goal in it.goals) it.goals - goal else it.goals + goal)
    }

    override fun selectLevel(level: ArabicLevel) = updateAnswers {
        if (it.styleTouched) {
            it.copy(level = level)
        } else {
            val help = OnboardingFlow.wantsReadingHelp(level)
            it.copy(level = level, showWordByWord = help, showTransliteration = help)
        }
    }

    // Reading view

    override fun setScript(script: ArabicScript) {
        updateAnswers { it.copy(script = script) }
        refreshPreview()
    }

    override fun setTranslation(id: String) {
        updateAnswers { it.copy(translationId = id) }
        refreshPreview()
    }

    override fun setWordByWord(on: Boolean) = updateAnswers { it.copy(showWordByWord = on, styleTouched = true) }

    override fun setTransliteration(on: Boolean) =
        updateAnswers { it.copy(showTransliteration = on, styleTouched = true) }

    private suspend fun loadTranslations() {
        val list = attempt { translations.list() }.orEmpty()
        _state.update { it.copy(translations = list) }
        val answers = _state.value.answers
        if (answers.translationId == null) {
            val id = attempt { translations.defaultFor(answers.language) }?.id
            updateAnswers { if (it.translationId == null) it.copy(translationId = id) else it }
        }
        if (_state.value.step == OnboardingStep.STYLE) refreshPreview()
    }

    /** Loads Al-Fatihah 1:1 through the ports (bundled, so it works offline). */
    private fun refreshPreview() {
        previewJob?.cancel()
        val answers = _state.value.answers
        val translationId = answers.translationId ?: FALLBACK_TRANSLATION
        previewJob = viewModelScope.launch {
            val text = attempt { scripture.read(1, translationId) }
            val indopak = if (answers.script == ArabicScript.INDOPAK) {
                attempt { scripture.indopakWords(1) }?.get(1)
            } else {
                null
            }
            val glossLanguages = attempt { wordByWord.glossLanguages() }.orEmpty()
            val gloss = GlossLanguageResolver.resolve(null, answers.language, glossLanguages)
            val words = attempt { wordByWord.words(1, gloss) }?.let { list -> list.firstOrNull { it.ayah == 1 } }
            ensureActive()
            val firstAyah = text?.ayat?.firstOrNull()
            val arabic = indopak ?: OnboardingFlow.previewWords(firstAyah?.arabic.orEmpty())
            val preview = arabic.mapIndexed { index, word ->
                PreviewWord(
                    id = index,
                    arabic = word,
                    gloss = words?.glosses?.getOrNull(index),
                    transliteration = words?.transliterations?.getOrNull(index),
                )
            }
            _state.update { it.copy(previewWords = preview, previewTranslation = firstAyah?.translation.orEmpty()) }
        }
    }

    // Daily goal and reminders

    override fun setDailyMinutes(minutes: Int) = updateAnswers { it.copy(dailyMinutes = minutes) }

    override fun setDailyReminder(on: Boolean) =
        updateAnswers { it.copy(reminders = it.reminders.copy(dailyReminderOn = on)) }

    override fun setVerseOfDay(on: Boolean) =
        updateAnswers { it.copy(reminders = it.reminders.copy(verseOfDayOn = on)) }

    override fun setReminderTime(hour: Int, minute: Int) =
        updateAnswers { it.copy(reminders = it.reminders.copy(hour = hour, minute = minute)) }

    override fun notificationPromptShown() {
        _state.update { it.copy(isAskingNotifications = true) }
    }

    /**
     * The answer to the system prompt, which the screen shows after "Allow"
     * (Android needs an Activity for it). A refusal turns both reminders off,
     * so nothing is promised that can't be shown.
     */
    override fun onNotificationPermissionResult(granted: Boolean) {
        context = context.copy(canAskNotifications = false)
        _state.update { it.copy(isAskingNotifications = false) }
        if (!granted) turnRemindersOff()
        goNext()
    }

    /** "Not now": no prompt, and no reminders. */
    override fun skipNotifications() {
        turnRemindersOff()
        goNext()
    }

    private fun turnRemindersOff() = updateAnswers {
        it.copy(reminders = it.reminders.copy(dailyReminderOn = false, verseOfDayOn = false))
    }

    // Sync

    /**
     * The `AuthSession` port has no sign-in call yet (task 019 waits for the
     * maintainer), so this reports "not set up", as iOS does when sign-in is
     * not configured. A reader already signed in simply moves on.
     */
    override fun signInWithGoogle() {
        _state.update { it.copy(signInError = null) }
        if (auth.user.value != null) {
            context = context.copy(isSignedIn = true)
            goNext()
            return
        }
        _state.update { it.copy(signInError = SignInError.NOT_CONFIGURED) }
    }

    // Finish

    /**
     * Saves every answer, then marks onboarding done. The order matters: the
     * flag goes last, so an interrupted finish shows onboarding again rather
     * than a half-set-up app. [onDone] runs right after the flag is written.
     */
    override fun finish(exit: OnboardingExit, onDone: (OnboardingExit) -> Unit) {
        if (_state.value.isFinishing) return
        _state.update { it.copy(isFinishing = true) }
        val chosen = _state.value.answers
        viewModelScope.launch {
            try {
                settings.update { s ->
                    s.copy(
                        appLanguageCode = chosen.language,
                        countryCode = chosen.country.ifEmpty { null },
                        arabicScript = chosen.script,
                        translationByLanguage = chosen.translationId
                            ?.let { s.translationByLanguage + (chosen.language to it) }
                            ?: s.translationByLanguage,
                        showWordByWord = chosen.showWordByWord,
                        showTransliteration = chosen.showTransliteration,
                    )
                }
                activity.setDailyGoal(chosen.dailyMinutes)
                profiles.save(chosen.profile)
                settings.update { it.copy(hasCompletedOnboarding = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Nothing marked done: the reader can tap again.
                _state.update { it.copy(isFinishing = false) }
                return@launch
            }
            onDone(exit)
        }
    }

    private inline fun updateAnswers(crossinline change: (OnboardingAnswers) -> OnboardingAnswers) {
        _state.update { it.copy(answers = change(it.answers)) }
    }

    /** Runs a port call; a failure becomes null (the step shows what it has), cancellation still cancels. */
    private suspend fun <T> attempt(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    private companion object {
        const val FALLBACK_TRANSLATION = "english_saheeh"

        /** Caps by code points so a surrogate pair is never cut in half. */
        fun capName(name: String): String {
            val max = ReaderProfile.MAX_NAME_LENGTH
            if (name.codePointCount(0, name.length) <= max) return name
            return name.substring(0, name.offsetByCodePoints(0, max))
        }
    }
}

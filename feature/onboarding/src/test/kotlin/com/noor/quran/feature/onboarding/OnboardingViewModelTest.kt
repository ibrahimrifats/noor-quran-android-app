package com.noor.quran.feature.onboarding

import com.noor.quran.core.data.ports.ReminderAuthorization
import com.noor.quran.core.model.AppUser
import com.noor.quran.core.model.ArabicLevel
import com.noor.quran.core.model.ArabicScript
import com.noor.quran.core.model.ReaderGreeting
import com.noor.quran.core.model.ReadingGoal
import com.noor.quran.core.settings.InMemorySettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class Fixture(
        val reminders: FakeReminderScheduler = FakeReminderScheduler(),
        val auth: FakeAuth = FakeAuth(),
        translations: StubTranslations = StubTranslations(),
    ) {
        val settings = InMemorySettingsStore()
        val activity = FakeActivityStore()
        val profiles = FakeProfileStore()
        val model = OnboardingViewModel(
            settings = settings,
            auth = auth,
            activity = activity,
            profiles = profiles,
            reminders = reminders,
            translations = translations,
            scripture = StubScripture(),
            wordByWord = StubWords(),
            initialLanguageCode = "en",
            deviceRegion = "bd",
        )
    }

    private fun TestScope.started(fixture: Fixture = Fixture()): Fixture {
        advanceUntilIdle()
        return fixture
    }

    private fun OnboardingViewModel.walkTo(step: OnboardingStep) {
        while (state.value.step != step) goNext()
    }

    @Test
    fun finishSavesEveryAnswerThenTheFlag() = runTest(dispatcher) {
        val fx = started()
        val model = fx.model
        model.selectLanguage("tr")
        advanceUntilIdle()
        model.selectCountry("TR")
        model.setFirstName("  Yusuf ")
        model.selectGreeting(ReaderGreeting.BROTHER)
        model.toggleGoal(ReadingGoal.RECITE)
        model.selectLevel(ArabicLevel.SLOW)
        model.setScript(ArabicScript.INDOPAK)
        model.setDailyMinutes(15)
        var exit: OnboardingExit? = null

        model.finish(OnboardingExit.READ_FATIHAH) { exit = it }
        advanceUntilIdle()

        val settings = fx.settings.settings.first()
        assertEquals("tr", settings.appLanguageCode)
        assertEquals("TR", settings.countryCode)
        assertEquals(ArabicScript.INDOPAK, settings.arabicScript)
        assertEquals("turkish_diyanet", settings.translationByLanguage["tr"])
        assertTrue(settings.showWordByWord && settings.showTransliteration)
        assertTrue(settings.hasCompletedOnboarding)
        assertEquals(15, fx.activity.state.value.dailyGoalMinutes)
        val profile = fx.profiles.current()
        assertEquals("Yusuf", profile.firstName)
        assertEquals(setOf(ReadingGoal.RECITE), profile.goals)
        assertEquals(ArabicLevel.SLOW, profile.arabicLevel)
        assertEquals(OnboardingExit.READ_FATIHAH, exit)
    }

    @Test
    fun aTouchedSwitchSurvivesALevelChange() = runTest(dispatcher) {
        val model = started().model
        model.setWordByWord(false)
        model.selectLevel(ArabicLevel.STARTING)
        assertFalse(model.state.value.answers.showWordByWord)
    }

    @Test
    fun notNowTurnsRemindersOffWithoutAPrompt() = runTest(dispatcher) {
        val fx = started()
        fx.model.walkTo(OnboardingStep.NOTIFY)
        fx.model.skipNotifications()
        assertFalse(fx.model.state.value.answers.reminders.isAnyOn)
        assertEquals(OnboardingStep.MIC, fx.model.state.value.step)
        assertEquals(0, fx.reminders.replaceCount)
    }

    @Test
    fun aDeniedPromptTurnsRemindersOff() = runTest(dispatcher) {
        val model = started().model
        model.walkTo(OnboardingStep.NOTIFY)
        model.notificationPromptShown()
        assertTrue(model.state.value.isAskingNotifications)
        model.onNotificationPermissionResult(false)
        assertFalse(model.state.value.answers.reminders.isAnyOn)
        assertFalse(model.state.value.isAskingNotifications)
        assertEquals(OnboardingStep.MIC, model.state.value.step)
    }

    @Test
    fun anAllowedPromptKeepsRemindersAndIsNotAskedAgain() = runTest(dispatcher) {
        val model = started().model
        model.walkTo(OnboardingStep.NOTIFY)
        model.onNotificationPermissionResult(true)
        assertTrue(model.state.value.answers.reminders.isAnyOn)
        model.goBack()
        model.goBack()
        assertEquals(OnboardingStep.DAILY, model.state.value.step)
        model.goNext()
        assertEquals(OnboardingStep.MIC, model.state.value.step)
    }

    @Test
    fun skipsTheNotificationStepWhenTheSystemAlreadyAnswered() = runTest(dispatcher) {
        val model = started(Fixture(reminders = FakeReminderScheduler(ReminderAuthorization.DENIED))).model
        model.walkTo(OnboardingStep.DAILY)
        model.goNext()
        assertEquals(OnboardingStep.MIC, model.state.value.step)
    }

    @Test
    fun backReturnsToTheScreenBefore() = runTest(dispatcher) {
        val model = started().model
        assertFalse(model.state.value.canGoBack)
        model.goNext()
        model.goNext()
        assertEquals(OnboardingStep.COUNTRY, model.state.value.step)
        model.goBack()
        assertEquals(OnboardingStep.LANGUAGE, model.state.value.step)
        assertFalse(model.state.value.movedForward)
    }

    @Test
    fun selectingALanguageWritesItAtOnceAndResetsTheTranslation() = runTest(dispatcher) {
        val fx = started()
        assertEquals("english_saheeh", fx.model.state.value.answers.translationId)
        fx.model.selectLanguage("tr")
        advanceUntilIdle()
        assertEquals("tr", fx.settings.settings.first().appLanguageCode)
        assertFalse(fx.settings.settings.first().hasCompletedOnboarding)
        assertEquals("turkish_diyanet", fx.model.state.value.answers.translationId)
        assertEquals(1, fx.model.state.value.languageRevision)
    }

    @Test
    fun theDeviceRegionIsDetectedAndPreselected() = runTest(dispatcher) {
        val state = started().model.state.value
        assertEquals("BD", state.detectedCountry)
        assertEquals("BD", state.answers.country)
        assertEquals("Bangladesh", state.countryName("BD"))
    }

    @Test
    fun theStyleStepLoadsAPreviewOfTheFirstAyah() = runTest(dispatcher) {
        val model = started().model
        model.walkTo(OnboardingStep.STYLE)
        advanceUntilIdle()
        val state = model.state.value
        assertEquals(4, state.previewWords.size)
        assertEquals("(of) Allah", state.previewWords[1].gloss)
        assertEquals("In the name of Allah", state.previewTranslation)
        model.setScript(ArabicScript.INDOPAK)
        advanceUntilIdle()
        assertEquals(2, model.state.value.previewWords.size)
    }

    @Test
    fun anOfflineCatalogLeavesTheTranslationEmpty() = runTest(dispatcher) {
        val model = started(Fixture(translations = StubTranslations(fail = true))).model
        assertTrue(model.state.value.translations.isEmpty())
        assertNull(model.state.value.answers.translationId)
        assertEquals("", model.state.value.translationLabel)
    }

    @Test
    fun signInReportsNotConfiguredWhileTheAdapterIsPending() = runTest(dispatcher) {
        val model = started().model
        assertFalse(model.state.value.isSignInAvailable)
        model.walkTo(OnboardingStep.SYNC)
        model.signInWithGoogle()
        assertEquals(SignInError.NOT_CONFIGURED, model.state.value.signInError)
        assertEquals(OnboardingStep.SYNC, model.state.value.step)
    }

    @Test
    fun aSignedInReaderSkipsSync() = runTest(dispatcher) {
        val model = started(Fixture(auth = FakeAuth(AppUser("u1")))).model
        model.walkTo(OnboardingStep.MODEL)
        model.goNext()
        assertEquals(OnboardingStep.DONE, model.state.value.step)
        assertFalse(model.state.value.canGoBack)
    }

    @Test
    fun finishRunsOnce() = runTest(dispatcher) {
        val model = started().model
        var calls = 0
        model.finish(OnboardingExit.HOME) { calls++ }
        model.finish(OnboardingExit.HOME) { calls++ }
        advanceUntilIdle()
        assertEquals(1, calls)
    }

    @Test
    fun aLongNameIsCapped() = runTest(dispatcher) {
        val model = started().model
        model.setFirstName("x".repeat(100))
        assertEquals(40, model.state.value.answers.firstName.length)
    }
}

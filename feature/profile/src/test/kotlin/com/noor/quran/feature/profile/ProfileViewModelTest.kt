package com.noor.quran.feature.profile

import com.noor.quran.core.data.ports.AuthSession
import com.noor.quran.core.data.ports.SignedOutAuthSession
import com.noor.quran.core.i18n.R
import com.noor.quran.core.model.AppAppearance
import com.noor.quran.core.model.AppUser
import com.noor.quran.core.model.ReaderSettings
import com.noor.quran.core.settings.InMemorySettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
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
class ProfileViewModelTest {
    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** iOS `setShowTajweedChecksPersistsThroughSettingsStore`. */
    @Test
    fun setShowTajweedChecksPersistsThroughSettingsStore() = runTest {
        val store = InMemorySettingsStore()
        val viewModel = ProfileViewModel(SignedOutAuthSession(), store) { "en" }
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.settings.showTajweedChecks)

        viewModel.setShowTajweedChecks(true)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.settings.showTajweedChecks)
        // What a relaunch would read back from the same store.
        assertTrue(store.settings.first().showTajweedChecks)
    }

    @Test
    fun setAppearanceAndLanguageGoThroughSettingsStore() = runTest {
        val store = InMemorySettingsStore()
        val viewModel = ProfileViewModel(SignedOutAuthSession(), store) { "en" }

        viewModel.setAppearance(AppAppearance.DARK)
        viewModel.setLanguage("ar")
        advanceUntilIdle()

        val saved = store.settings.first()
        assertEquals(AppAppearance.DARK, saved.appearance)
        assertEquals("ar", saved.appLanguageCode)
        assertEquals("ar", viewModel.uiState.value.languageCode)
    }

    @Test
    fun languageFallsBackToOfferedSystemLanguageThenEnglish() = runTest {
        val legacy = InMemorySettingsStore(ReaderSettings(appLanguageCode = "bn"))
        val turkish = ProfileViewModel(SignedOutAuthSession(), legacy) { "tr" }
        val german = ProfileViewModel(SignedOutAuthSession(), InMemorySettingsStore()) { "de" }
        advanceUntilIdle()

        assertEquals("tr", turkish.uiState.value.languageCode)
        assertEquals("en", german.uiState.value.languageCode)
        assertEquals(ProfileViewModel.OFFERED_LANGUAGE_CODES, german.uiState.value.languages.map { it.code })
    }

    @Test
    fun signInWithoutConfiguredSessionShowsNotConfigured() = runTest {
        val viewModel = ProfileViewModel(SignedOutAuthSession(), InMemorySettingsStore()) { "en" }

        viewModel.signInWithGoogle()
        advanceUntilIdle()

        assertEquals(R.string.auth_notConfigured, viewModel.uiState.value.authError)
        assertFalse(viewModel.uiState.value.isSigningIn)
        assertNull(viewModel.uiState.value.user)
    }

    @Test
    fun signedInUserIsShownAndSignOutClearsIt() = runTest {
        val auth = FakeAuthSession(AppUser(id = "u1", email = "a@b.c", displayName = "Amina"))
        val viewModel = ProfileViewModel(auth, InMemorySettingsStore()) { "en" }
        advanceUntilIdle()
        assertEquals("Amina", viewModel.uiState.value.user?.displayName)

        viewModel.signOut()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.user)
    }

    @Test
    fun languageNamesAreEndonyms() {
        assertEquals("English", ProfileViewModel.languageDisplayName("en"))
    }
}

private class FakeAuthSession(user: AppUser?) : AuthSession {
    private val state = MutableStateFlow(user)
    override val user: StateFlow<AppUser?> = state
    override val isAvailable: Boolean = true

    override suspend fun signOut() {
        state.value = null
    }
}

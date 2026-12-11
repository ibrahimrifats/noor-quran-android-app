package com.noor.quran.feature.profile

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noor.quran.core.data.ports.AuthSession
import com.noor.quran.core.i18n.R
import com.noor.quran.core.model.AppAppearance
import com.noor.quran.core.model.AppUser
import com.noor.quran.core.model.ReaderSettings
import com.noor.quran.core.settings.SettingsStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

/** One entry of the UI-language picker: the code and its name in that language. */
public data class LanguageOption(val code: String, val name: String)

/** Everything the Profile tab shows (iOS `ProfileViewModel`'s published properties). */
public data class ProfileUiState(
    val user: AppUser? = null,
    val settings: ReaderSettings = ReaderSettings.DEFAULT,
    val isSigningIn: Boolean = false,
    @StringRes val authError: Int? = null,
    /** The language the UI really uses, so the picker never shows a blank value. */
    val languageCode: String = "en",
    val languages: List<LanguageOption> = emptyList(),
    /** Name of the saved country in the device language; null when none is saved. */
    val countryName: String? = null,
)

/**
 * Profile & Settings tab (iOS `ProfileViewModel`): the account, the UI
 * language, the appearance and the tajweed-checks opt-in. Every change goes
 * through [SettingsStore]; the screen shows what the store emits back.
 */
public class ProfileViewModel(
    private val auth: AuthSession,
    private val settings: SettingsStore,
    /** The device's language code; injectable so tests don't depend on the JVM locale. */
    private val systemLanguageCode: () -> String = { Locale.getDefault().toLanguageTag().substringBefore('-') },
) : ViewModel() {

    private data class Transient(val isSigningIn: Boolean = false, @StringRes val authError: Int? = null)

    private val transient = MutableStateFlow(Transient())
    private val languages: List<LanguageOption> = OFFERED_LANGUAGE_CODES.map { LanguageOption(it, languageDisplayName(it)) }

    public val uiState: StateFlow<ProfileUiState> =
        combine(auth.user, settings.settings, transient) { user, current, extra ->
            ProfileUiState(
                user = user,
                settings = current,
                isSigningIn = extra.isSigningIn,
                authError = extra.authError,
                languageCode = activeLanguageCode(current.appLanguageCode, systemLanguageCode()),
                languages = languages,
                countryName = current.countryCode?.let(::countryDisplayName),
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, ProfileUiState(languages = languages))

    /**
     * The [AuthSession] port has no sign-in call until the maintainer approves
     * Google sign-in (task 019), so this ends as iOS does when sign-in is not
     * configured: with the "not set up" message.
     */
    public fun signInWithGoogle() {
        if (transient.value.isSigningIn) return
        transient.value = Transient(authError = R.string.auth_notConfigured)
    }

    public fun signOut() {
        viewModelScope.launch {
            // A failed sign-out leaves the session as it was; the user flow shows the truth.
            runCatching { auth.signOut() }
            transient.update { it.copy(authError = null) }
        }
    }

    public fun setLanguage(code: String) {
        viewModelScope.launch { settings.update { it.copy(appLanguageCode = code) } }
    }

    public fun setAppearance(appearance: AppAppearance) {
        viewModelScope.launch { settings.update { it.copy(appearance = appearance) } }
    }

    public fun setShowTajweedChecks(enabled: Boolean) {
        viewModelScope.launch { settings.update { it.copy(showTajweedChecks = enabled) } }
    }

    public companion object {
        /** The UI languages the app offers, in picker order (iOS `L10n.offeredLanguageCodes`). */
        public val OFFERED_LANGUAGE_CODES: List<String> = listOf("en", "ar", "tr", "es", "ja", "id", "zh")

        /** The saved language if offered, else the device language if offered, else English (iOS `L10n`). */
        internal fun activeLanguageCode(saved: String?, system: String): String = when {
            saved != null && saved in OFFERED_LANGUAGE_CODES -> saved
            system in OFFERED_LANGUAGE_CODES -> system
            else -> "en"
        }

        /** The language's own name, each word capitalised (iOS `localizedString(forLanguageCode:).capitalized`). */
        internal fun languageDisplayName(code: String): String {
            val locale = Locale.forLanguageTag(code)
            val name = locale.getDisplayLanguage(locale).ifBlank { return code }
            return name.split(' ').joinToString(" ") { word ->
                word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
            }
        }

        private fun countryDisplayName(code: String): String? = runCatching {
            Locale.Builder().setRegion(code).build().getDisplayCountry(Locale.getDefault())
        }.getOrNull()?.takeIf { it.isNotBlank() }
    }
}

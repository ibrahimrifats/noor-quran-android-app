package com.noor.quran

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.noor.quran.core.design.NoorTheme
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.model.AppAppearance
import com.noor.quran.core.model.ReaderDestination
import com.noor.quran.core.model.ReaderMode
import com.noor.quran.core.model.ReaderSettings
import com.noor.quran.feature.onboarding.OnboardingExit
import com.noor.quran.feature.onboarding.OnboardingScreen
import com.noor.quran.feature.onboarding.OnboardingViewModel
import kotlinx.coroutines.flow.map
import java.util.Locale

/**
 * The app's root (iOS `RootView`): loading, then onboarding until it is
 * completed, then the tabs. Navigation lives here so features never import
 * each other: a feature reports "open surah 2 in AI mode", the root decides
 * which screen that is.
 */
@Composable
fun NoorRoot(container: AppContainer) {
    // Null until the stored settings arrive, so onboarding never flashes for a returning reader.
    val stored by remember(container) { container.settings.settings.map<ReaderSettings, ReaderSettings?> { it } }
        .collectAsStateWithLifecycle(initialValue = null)
    val settings = stored ?: ReaderSettings.DEFAULT
    val loaded = stored != null

    val language = AppLocale.effectiveLanguage(settings.appLanguageCode)
    val dark = when (settings.appearance) {
        AppAppearance.DARK -> true
        AppAppearance.LIGHT -> false
        null -> isSystemInDarkTheme()
    }

    ProvideAppLocale(language) {
        NoorTheme(darkTheme = dark) {
            val localized = LocalContext.current
            // Reminder text is frozen when scheduled: refresh at launch and whenever the language changes.
            LaunchedEffect(container, settings.hasCompletedOnboarding, language) {
                if (settings.hasCompletedOnboarding) runCatching { container.refreshReminders(localized) }
            }
            when {
                !loaded -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = NoorThemeTokens.colors.accent)
                }
                !settings.hasCompletedOnboarding -> OnboardingRoot(container, language)
                else -> MainTabs(container, language)
            }
        }
    }
}

@Composable
private fun OnboardingRoot(container: AppContainer, language: String) {
    // Made once and kept: the language step writes settings at once, and a
    // model rebuilt on that change would restart the flow (same as iOS).
    val model: OnboardingViewModel = viewModel {
        OnboardingViewModel(
            settings = container.settings,
            auth = container.auth,
            activity = container.activity,
            profiles = container.profiles,
            reminders = container.reminderScheduler,
            translations = container.translations,
            scripture = container.scripture,
            wordByWord = container.wordByWord,
            initialLanguageCode = language,
            deviceRegion = Locale.getDefault().country.ifBlank { null },
        )
    }
    OnboardingScreen(
        viewModel = model,
        onFinished = { exit ->
            if (exit == OnboardingExit.READ_FATIHAH) {
                PendingRoute.destination = ReaderDestination(1, ReaderMode.READ)
            }
        },
        logo = painterResource(R.drawable.noor_logo),
    )
}

/**
 * A reader route chosen before the tabs exist (onboarding's "Read Al-Fatihah").
 * Read once by [MainTabs] when it first appears.
 */
internal object PendingRoute {
    var destination: ReaderDestination? = null

    fun take(): ReaderDestination? = destination.also { destination = null }
}

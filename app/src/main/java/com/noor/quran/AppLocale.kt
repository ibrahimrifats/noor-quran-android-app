package com.noor.quran

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.noor.quran.core.i18n.LocaleDefaults
import java.util.Locale

/**
 * The app's UI language (iOS `L10n`). The app ships its interface in these
 * seven languages only (product decision, same list as iOS); every screen,
 * the language pickers and the fallback below use it.
 */
object AppLocale {
    val offeredLanguageCodes: List<String> = listOf("en", "ar", "tr", "es", "ja", "id", "zh")

    /** The reader's choice when offered, else the first offered device language, else English. */
    fun effectiveLanguage(chosen: String?, deviceLocales: List<Locale> = systemLocales()): String {
        if (chosen != null && chosen in offeredLanguageCodes) return chosen
        return deviceLocales.map { it.language }.firstOrNull { it in offeredLanguageCodes } ?: "en"
    }

    /**
     * [base] (the activity) with its resources in [languageCode]. A wrapper,
     * not createConfigurationContext alone: startActivity (share sheet) and
     * permission prompts still need the activity behind it.
     */
    fun localized(base: Context, languageCode: String): Context {
        val config = Configuration(base.resources.configuration)
        val locale = Locale.forLanguageTag(languageCode)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        val resources = base.createConfigurationContext(config).resources
        return object : ContextWrapper(base) {
            override fun getResources(): Resources = resources
        }
    }

    private fun systemLocales(): List<Locale> {
        val list = LocaleList.getDefault()
        return (0 until list.size()).map { list[it] }
    }
}

/**
 * Gives everything inside it the chosen UI language and its direction (RTL
 * for Arabic), without restarting the activity, on every Android version.
 */
@Composable
fun ProvideAppLocale(languageCode: String, content: @Composable () -> Unit) {
    val base = LocalContext.current
    val localized = remember(base, languageCode) { AppLocale.localized(base, languageCode) }
    val direction = if (LocaleDefaults.isRightToLeft(languageCode)) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(
        LocalContext provides localized,
        LocalConfiguration provides localized.resources.configuration,
        LocalLayoutDirection provides direction,
        content = content,
    )
}

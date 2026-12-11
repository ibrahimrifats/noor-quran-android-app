package com.noor.quran.feature.onboarding

import java.text.Collator
import java.text.DateFormat
import java.util.Calendar
import java.util.Locale

/** One UI language row: its name in itself and in the current UI language. */
data class LanguageOption(
    val code: String,
    /** The language's name in itself ("العربية", "Türkçe"), as the design asks. */
    val nativeName: String,
    /** The name in the current UI language, shown under the native one. */
    val localizedName: String,
)

data class CountryOption(val code: String, val name: String)

/**
 * Names of languages, countries and times from the JDK's locale data
 * (iOS uses `Locale` the same way). Pure: no Android API, so it runs in JVM tests.
 */
internal object OnboardingLocales {
    /** The seven UI languages the app offers (iOS `L10n.offeredLanguageCodes`). */
    val OFFERED_LANGUAGES: List<String> = listOf("en", "ar", "tr", "es", "ja", "id", "zh")

    fun locale(code: String): Locale = Locale.forLanguageTag(code)

    fun languages(uiLanguage: String): List<LanguageOption> {
        val display = locale(uiLanguage)
        return OFFERED_LANGUAGES.map { code ->
            val own = locale(code)
            val native = own.getDisplayLanguage(own).ifEmpty { code }
            val localized = own.getDisplayLanguage(display).ifEmpty { native }
            LanguageOption(code, capitalized(native, own), localized)
        }
    }

    /** The name of [code] in [uiLanguage], capitalised for it ("Türkçe", "English"). */
    fun languageName(code: String, uiLanguage: String): String {
        val display = locale(uiLanguage)
        val name = locale(code).getDisplayLanguage(display).ifEmpty { code }
        return capitalized(name, display)
    }

    fun countryName(code: String, uiLanguage: String): String {
        val name = Locale.Builder().setRegion(code).build().getDisplayCountry(locale(uiLanguage))
        return name.ifEmpty { code }
    }

    /** Every ISO 3166 country named in [uiLanguage], sorted for it. O(n log n), n ≈ 250. */
    fun countries(uiLanguage: String): List<CountryOption> {
        val collator = Collator.getInstance(locale(uiLanguage))
        return Locale.getISOCountries()
            .filter { it.length == 2 && it.all(Char::isLetter) }
            .map { CountryOption(it.uppercase(Locale.ROOT), countryName(it, uiLanguage)) }
            .sortedWith { a, b -> collator.compare(a.name, b.name) }
    }

    fun filterCountries(all: List<CountryOption>, query: String): List<CountryOption> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return all
        return all.filter {
            it.name.contains(trimmed, ignoreCase = true) || it.code.contains(trimmed, ignoreCase = true)
        }
    }

    /** "6:30 AM" / "06:30", the short time style of [uiLanguage]. */
    fun timeText(hour: Int, minute: Int, uiLanguage: String): String {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
        }
        return DateFormat.getTimeInstance(DateFormat.SHORT, locale(uiLanguage)).format(calendar.time)
    }

    fun capitalized(text: String, locale: Locale): String = text.replaceFirstChar { it.titlecase(locale) }
}

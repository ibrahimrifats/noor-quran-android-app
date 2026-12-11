package com.noor.quran.core.model

/**
 * The app's colour theme, matching iOS `AppAppearance` and the web's `Theme`
 * ("light" | "dark").
 */
public enum class AppAppearance(public val rawValue: String) {
    LIGHT("light"),
    DARK("dark"),
    ;

    public companion object {
        public fun fromRaw(value: String?): AppAppearance? = entries.firstOrNull { it.rawValue == value }
    }
}

/**
 * The reader's on-device settings, matching the web's `ReaderSettings`
 * (`apps/web/src/lib/reader/reader-settings.ts`) and iOS `ReaderSettings.swift`.
 * Stored on the device only; never uploaded (INVARIANTS #4).
 */
public data class ReaderSettings(
    val showArabic: Boolean = true,
    val showTranslation: Boolean = true,
    val showTransliteration: Boolean = false,
    val showWordByWord: Boolean = false,
    val translationByLanguage: Map<String, String> = emptyMap(),
    val wordByWordByLanguage: Map<String, String> = emptyMap(),
    /** Null means "use the language's default script" (IndoPak for bn/ur/hi/as/pa, Uthmani otherwise). */
    val arabicScript: ArabicScript? = null,
    /** Null means "use the responsive default size" (24 on phone). */
    val arabicFontSize: Int? = null,
    /** Null means "use the responsive default size" (14 on phone). */
    val translationFontSize: Int? = null,
    /** User's chosen app UI language code (e.g. "en", "ar", "bn"). Null follows system locale. */
    val appLanguageCode: String? = null,
    /** User's chosen country ISO region code (stored locally only). */
    val countryCode: String? = null,
    /** Light or dark; null follows the system setting. */
    val appearance: AppAppearance? = null,
    val hasCompletedOnboarding: Boolean = false,
    /** Learner opt-in for unvalidated post-take tajweed checks (default off). */
    val showTajweedChecks: Boolean = false,
) {
    public val effectiveArabicFontSize: Int
        get() = clampArabic(arabicFontSize ?: DEFAULT_PHONE_ARABIC_SIZE)

    public val effectiveTranslationFontSize: Int
        get() = clampTranslation(translationFontSize ?: DEFAULT_PHONE_TRANSLATION_SIZE)

    public fun translationId(languageCode: String): String? = translationByLanguage[languageCode]

    public fun wordByWordLanguage(languageCode: String): String? = wordByWordByLanguage[languageCode]

    public fun clamped(): ReaderSettings = copy(
        arabicFontSize = arabicFontSize?.let(::clampArabic),
        translationFontSize = translationFontSize?.let(::clampTranslation),
    )

    public companion object {
        public val ARABIC_SIZE_RANGE: IntRange = 20..56
        public val TRANSLATION_SIZE_RANGE: IntRange = 13..26
        public const val DEFAULT_PHONE_ARABIC_SIZE: Int = 24
        public const val DEFAULT_PHONE_TRANSLATION_SIZE: Int = 14

        public val DEFAULT: ReaderSettings = ReaderSettings()

        public fun clampArabic(size: Int): Int = size.coerceIn(ARABIC_SIZE_RANGE)

        public fun clampTranslation(size: Int): Int = size.coerceIn(TRANSLATION_SIZE_RANGE)
    }
}

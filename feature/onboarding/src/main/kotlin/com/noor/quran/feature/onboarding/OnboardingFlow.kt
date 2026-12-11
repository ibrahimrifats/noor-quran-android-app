package com.noor.quran.feature.onboarding

import com.noor.quran.core.model.ArabicLevel
import com.noor.quran.core.model.ArabicScript
import com.noor.quran.core.model.ReaderGreeting
import com.noor.quran.core.model.ReaderProfile
import com.noor.quran.core.model.ReadingGoal
import com.noor.quran.core.model.ReminderPlan
import java.util.Locale

/** The 13 screens of the onboarding design, in order (iOS `OnboardingStep`). */
enum class OnboardingStep {
    WELCOME,
    LANGUAGE,
    COUNTRY,
    ABOUT,
    GOALS,
    LEVEL,
    STYLE,
    DAILY,
    NOTIFY,
    MIC,
    MODEL,
    SYNC,
    DONE,
    ;

    /** 1…11 for the progress bar; null on Welcome and All set. */
    val progressIndex: Int?
        get() = ordinal.takeIf { it in 1..PROGRESS_COUNT }

    companion object {
        /** The progress bar counts the 11 question screens, not Welcome or All set. */
        const val PROGRESS_COUNT: Int = 11
    }
}

/** Where the reader goes after "All set". */
enum class OnboardingExit { HOME, READ_FATIHAH }

/**
 * Everything the reader chose. Nothing is saved until they finish, except
 * the UI language, which has to change at once so the next screens read in it.
 */
data class OnboardingAnswers(
    val language: String,
    val country: String,
    val script: ArabicScript,
    val firstName: String = "",
    val greeting: ReaderGreeting? = null,
    val goals: Set<ReadingGoal> = emptySet(),
    val level: ArabicLevel? = null,
    val translationId: String? = null,
    val showWordByWord: Boolean = false,
    val showTransliteration: Boolean = false,
    /**
     * Set once the reader flips a reading-view switch, so a later change of
     * Arabic level no longer overrides their choice.
     */
    val styleTouched: Boolean = false,
    val dailyMinutes: Int = 10,
    val reminders: ReminderPlan = ReminderPlan(dailyReminderOn = true, verseOfDayOn = true),
) {
    /** The [ReaderProfile] to store when onboarding finishes. */
    val profile: ReaderProfile
        get() = ReaderProfile(
            firstName = firstName,
            greeting = greeting,
            goals = goals,
            arabicLevel = level,
            dailyMinutes = dailyMinutes,
            reminders = reminders,
        )
}

/** The daily goals the design offers, in minutes. */
enum class DailyGoalChoice(val minutes: Int) {
    EASY(5),
    STEADY(10),
    FOCUSED(15),
    SERIOUS(30),
}

/** Pure navigation rules, kept apart from the view model so they are tested alone. */
object OnboardingFlow {
    data class Context(
        /** The system notification prompt has not been answered yet. */
        val canAskNotifications: Boolean,
        val isSignedIn: Boolean,
    )

    /**
     * The step after [step], skipping screens that have nothing to ask:
     * - Notifications, when no reminder is on (INVARIANTS #4: a permission is
     *   asked only for a feature the reader turned on) or the prompt was answered.
     * - Sync, when the reader is already signed in.
     */
    fun next(step: OnboardingStep, answers: OnboardingAnswers, context: Context): OnboardingStep? {
        val steps = OnboardingStep.entries
        var index = step.ordinal + 1
        while (index < steps.size && shouldSkip(steps[index], answers, context)) index++
        return steps.getOrNull(index)
    }

    internal fun shouldSkip(step: OnboardingStep, answers: OnboardingAnswers, context: Context): Boolean =
        when (step) {
            OnboardingStep.NOTIFY -> !answers.reminders.isAnyOn || !context.canAskNotifications
            OnboardingStep.SYNC -> context.isSignedIn
            else -> false
        }

    /** Readers who are still learning get word-by-word meanings and transliteration switched on. */
    fun wantsReadingHelp(level: ArabicLevel): Boolean = when (level) {
        ArabicLevel.STARTING, ArabicLevel.SLOW -> true
        ArabicLevel.FLUENT, ArabicLevel.HAFIZ -> false
    }

    /**
     * Splits an ayah into words for the preview, dropping anything without an
     * Arabic letter (ayah-end markers, digits).
     */
    fun previewWords(arabic: String): List<String> =
        arabic.split(WHITESPACE).filter { word ->
            word.any { it.code in 0x0620..0x064A || it.code in 0x0671..0x06D3 }
        }

    /** "english_saheeh" → "Saheeh". Same rule as the reader's translation picker. */
    fun translationName(id: String): String {
        val parts = id.split('_').filter { it.isNotEmpty() }
        if (parts.size <= 1) return capitalizeWords(id)
        return parts.drop(1).joinToString(" ") { capitalizeWords(it) }
    }

    /** Regional-indicator flag for an ISO 3166 code ("BD" → 🇧🇩). */
    fun flag(code: String): String = buildString {
        code.uppercase(Locale.ROOT).forEach { char ->
            if (char in 'A'..'Z') appendCodePoint(REGIONAL_INDICATOR_A + (char - 'A'))
        }
    }

    private fun capitalizeWords(text: String): String = text.split(' ').joinToString(" ") { word ->
        word.lowercase(Locale.ROOT).replaceFirstChar { it.titlecase(Locale.ROOT) }
    }

    private val WHITESPACE = Regex("\\s+")
    private const val REGIONAL_INDICATOR_A = 0x1F1E6
}

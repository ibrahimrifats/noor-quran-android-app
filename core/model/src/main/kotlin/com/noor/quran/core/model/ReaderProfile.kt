package com.noor.quran.core.model

/** How the reader would like to be addressed. Used only for wording; never shared. */
public enum class ReaderGreeting(public val rawValue: String) {
    BROTHER("brother"),
    SISTER("sister"),
    PREFER_NOT("preferNot"),
}

/** Why the reader opened the app. Used to suggest a first step. */
public enum class ReadingGoal(public val rawValue: String) {
    DAILY("daily"),
    MEANING("meaning"),
    RECITE("recite"),
    MEMORIZE("memorize"),
    KHATM("khatm"),
}

/** The reader's own sense of their Arabic reading. It is not a test or a grade. */
public enum class ArabicLevel(public val rawValue: String) {
    STARTING("starting"),
    SLOW("slow"),
    FLUENT("fluent"),
    HAFIZ("hafiz"),
}

/** Local reminders the reader chose. Scheduled on the device only (INVARIANTS #4). */
public class ReminderPlan(
    public val dailyReminderOn: Boolean = false,
    hour: Int = DEFAULT_HOUR,
    minute: Int = DEFAULT_MINUTE,
    public val verseOfDayOn: Boolean = false,
) {
    public val hour: Int = hour.coerceIn(0, 23)
    public val minute: Int = minute.coerceIn(0, 59)

    public val isAnyOn: Boolean get() = dailyReminderOn || verseOfDayOn

    public fun copy(
        dailyReminderOn: Boolean = this.dailyReminderOn,
        hour: Int = this.hour,
        minute: Int = this.minute,
        verseOfDayOn: Boolean = this.verseOfDayOn,
    ): ReminderPlan = ReminderPlan(dailyReminderOn, hour, minute, verseOfDayOn)

    override fun equals(other: Any?): Boolean = other is ReminderPlan &&
        dailyReminderOn == other.dailyReminderOn && hour == other.hour &&
        minute == other.minute && verseOfDayOn == other.verseOfDayOn

    override fun hashCode(): Int = listOf(dailyReminderOn, hour, minute, verseOfDayOn).hashCode()

    override fun toString(): String = "ReminderPlan(daily=$dailyReminderOn, $hour:$minute, verse=$verseOfDayOn)"

    public companion object {
        public const val DEFAULT_HOUR: Int = 6
        public const val DEFAULT_MINUTE: Int = 30
    }
}

/** What the reader told us during onboarding. Kept on the device only. */
public class ReaderProfile(
    firstName: String? = null,
    public val greeting: ReaderGreeting? = null,
    public val goals: Set<ReadingGoal> = emptySet(),
    public val arabicLevel: ArabicLevel? = null,
    public val dailyMinutes: Int? = null,
    public val reminders: ReminderPlan = ReminderPlan(),
) {
    public val firstName: String? = cleanName(firstName)

    public fun copy(
        firstName: String? = this.firstName,
        greeting: ReaderGreeting? = this.greeting,
        goals: Set<ReadingGoal> = this.goals,
        arabicLevel: ArabicLevel? = this.arabicLevel,
        dailyMinutes: Int? = this.dailyMinutes,
        reminders: ReminderPlan = this.reminders,
    ): ReaderProfile = ReaderProfile(firstName, greeting, goals, arabicLevel, dailyMinutes, reminders)

    override fun equals(other: Any?): Boolean = other is ReaderProfile &&
        firstName == other.firstName && greeting == other.greeting && goals == other.goals &&
        arabicLevel == other.arabicLevel && dailyMinutes == other.dailyMinutes && reminders == other.reminders

    override fun hashCode(): Int = listOf(firstName, greeting, goals, arabicLevel, dailyMinutes, reminders).hashCode()

    public companion object {
        public val EMPTY: ReaderProfile = ReaderProfile()
        public const val MAX_NAME_LENGTH: Int = 40

        /**
         * Trims spaces, drops control characters and caps the length, so a
         * pasted paragraph cannot end up in a notification or a header.
         */
        public fun cleanName(raw: String?): String? {
            if (raw == null) return null
            val kept = raw.filterNot { Character.isISOControl(it) }.trim()
            if (kept.isEmpty()) return null
            // Cap by code points so a surrogate pair is never cut in half.
            val end = if (kept.codePointCount(0, kept.length) > MAX_NAME_LENGTH) {
                kept.offsetByCodePoints(0, MAX_NAME_LENGTH)
            } else {
                kept.length
            }
            return kept.substring(0, end)
        }
    }
}

/** A signed-in Noor user (optional: reading never requires an account). */
public data class AppUser(
    val id: String,
    val email: String? = null,
    val displayName: String? = null,
    val avatarUrl: String? = null,
)

public enum class FeedbackType(public val rawValue: String) { BUG("bug"), IDEA("idea"), CONTENT("content"), PRAISE("praise") }

public enum class FeedbackArea(public val rawValue: String) {
    READER("reader"),
    AUDIO("audio"),
    AI_PRACTICE("ai_practice"),
    RAMADAN("ramadan"),
    OTHER("other"),
}

/** One feedback message (task 023). Rating is clamped to 1..5 and the message trimmed. */
public class FeedbackInput(
    rating: Int,
    public val type: FeedbackType,
    public val area: FeedbackArea,
    message: String,
    public val includeDeviceInfo: Boolean = true,
    /** The screen name, e.g. "profile". */
    public val pagePath: String,
) {
    public val rating: Int = rating.coerceIn(1, 5)
    public val message: String = message.trim()

    public val isValid: Boolean
        get() = message.isNotEmpty() && message.length <= MAX_MESSAGE_LENGTH

    public companion object {
        public const val MAX_MESSAGE_LENGTH: Int = 1000
    }
}

public enum class FeedbackError { INVALID_MESSAGE, RATE_LIMITED, NOT_CONFIGURED, SEND_FAILED }

public class FeedbackException(public val error: FeedbackError) : Exception(error.name)

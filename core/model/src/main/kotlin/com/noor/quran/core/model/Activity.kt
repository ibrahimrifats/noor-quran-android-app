package com.noor.quran.core.model

import java.util.Calendar
import java.util.TimeZone

/** A single on-device reading or recitation practice event (never uploaded). */
public data class ActivityEvent(
    val surah: Int,
    val ayatCount: Int,
    val minutes: Int,
    val isPractice: Boolean = false,
    val atMs: Long = System.currentTimeMillis(),
)

/** Aggregated reading activity for one local calendar day (`yyyy-MM-dd`). */
public data class DailyActivity(
    val dayKey: String,
    val minutes: Int = 0,
    val ayatRead: Int = 0,
    val practiceSessions: Int = 0,
) {
    internal val isActive: Boolean get() = minutes > 0 || ayatRead > 0
}

/** Full on-device reading activity log (task 015, iOS `ActivityLog`). */
public data class ActivityLog(
    val dailyGoalMinutes: Int = DEFAULT_DAILY_GOAL_MINUTES,
    val days: Map<String, DailyActivity> = emptyMap(),
    /** Most recent first, at most [MAX_RECENT_SURAHS]. */
    val recentSurahs: List<Int> = emptyList(),
) {
    /** Adds [event] to its local day and moves its surah to the front of [recentSurahs]. */
    public fun recording(event: ActivityEvent, timeZone: TimeZone = TimeZone.getDefault()): ActivityLog {
        val key = DayKeys.of(event.atMs, timeZone)
        val prev = days[key] ?: DailyActivity(key)
        val entry = prev.copy(
            minutes = prev.minutes + event.minutes.coerceAtLeast(0),
            ayatRead = prev.ayatRead + event.ayatCount.coerceAtLeast(0),
            practiceSessions = prev.practiceSessions + if (event.isPractice) 1 else 0,
        )
        val recent = (listOf(event.surah) + recentSurahs.filterNot { it == event.surah }).take(MAX_RECENT_SURAHS)
        return copy(days = days + (key to entry), recentSurahs = recent)
    }

    public fun stats(nowMs: Long = System.currentTimeMillis(), timeZone: TimeZone = TimeZone.getDefault()): ActivityStats {
        val todayKey = DayKeys.of(nowMs, timeZone)
        val today = days[todayKey] ?: DailyActivity(todayKey)
        val week = (6 downTo 0).map { offset ->
            val key = DayKeys.addDays(todayKey, -offset, timeZone)
            days[key] ?: DailyActivity(key)
        }
        val current = currentStreak(todayKey, timeZone)
        return ActivityStats(
            todayMinutes = today.minutes,
            todayAyat = today.ayatRead,
            dailyGoalMinutes = dailyGoalMinutes,
            currentStreak = current,
            longestStreak = maxOf(longestStreak(timeZone), current),
            totalMinutes = days.values.sumOf { it.minutes },
            totalAyat = days.values.sumOf { it.ayatRead },
            totalPracticeSessions = days.values.sumOf { it.practiceSessions },
            lastSevenDays = week,
        )
    }

    /** Consecutive active days ending today; a day not read yet today keeps yesterday's streak alive. */
    private fun currentStreak(todayKey: String, timeZone: TimeZone): Int {
        var cursor = if (days[todayKey]?.isActive == true) todayKey else DayKeys.addDays(todayKey, -1, timeZone)
        var streak = 0
        while (days[cursor]?.isActive == true) {
            streak += 1
            cursor = DayKeys.addDays(cursor, -1, timeZone)
        }
        return streak
    }

    private fun longestStreak(timeZone: TimeZone): Int {
        var longest = 0
        var run = 0
        var previous: String? = null
        for (key in days.values.filter { it.isActive }.map { it.dayKey }.sorted()) {
            run = if (previous != null && DayKeys.addDays(previous, 1, timeZone) == key) run + 1 else 1
            longest = maxOf(longest, run)
            previous = key
        }
        return longest
    }

    public companion object {
        public const val DEFAULT_DAILY_GOAL_MINUTES: Int = 15
        public const val MIN_DAILY_GOAL: Int = 5
        public const val MAX_DAILY_GOAL: Int = 180
        public const val MAX_RECENT_SURAHS: Int = 10
        public val EMPTY: ActivityLog = ActivityLog()

        public fun clampGoal(minutes: Int): Int = minutes.coerceIn(MIN_DAILY_GOAL, MAX_DAILY_GOAL)
    }
}

public data class ActivityStats(
    val todayMinutes: Int,
    val todayAyat: Int,
    val dailyGoalMinutes: Int,
    val currentStreak: Int,
    val longestStreak: Int,
    val totalMinutes: Int,
    val totalAyat: Int,
    val totalPracticeSessions: Int,
    /** Oldest first, today last. */
    val lastSevenDays: List<DailyActivity>,
) {
    public val goalProgress: Double
        get() = if (dailyGoalMinutes <= 0) 0.0 else minOf(1.0, todayMinutes.toDouble() / dailyGoalMinutes)
}

/**
 * Local calendar day keys (`yyyy-MM-dd`). Uses [Calendar] rather than
 * java.time so the app needs no desugaring on API 24–25.
 */
public object DayKeys {
    public fun of(epochMs: Long, timeZone: TimeZone = TimeZone.getDefault()): String {
        val c = Calendar.getInstance(timeZone).apply { timeInMillis = epochMs }
        return format(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
    }

    /** Local midnight that starts [dayKey], or null when the key is malformed. */
    public fun startMs(dayKey: String, timeZone: TimeZone = TimeZone.getDefault()): Long? {
        val parts = dayKey.split("-").mapNotNull { it.toIntOrNull() }
        if (parts.size != 3 || parts[1] !in 1..12 || parts[2] !in 1..31) return null
        return Calendar.getInstance(timeZone).apply {
            clear()
            set(parts[0], parts[1] - 1, parts[2])
        }.timeInMillis
    }

    public fun addDays(dayKey: String, days: Int, timeZone: TimeZone = TimeZone.getDefault()): String {
        val start = startMs(dayKey, timeZone) ?: return dayKey
        val c = Calendar.getInstance(timeZone).apply {
            timeInMillis = start
            add(Calendar.DAY_OF_MONTH, days)
        }
        return format(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
    }

    /** Whole local days from [fromMs]'s day to [toMs]'s day (negative when [toMs] is earlier). */
    public fun daysBetween(fromMs: Long, toMs: Long, timeZone: TimeZone = TimeZone.getDefault()): Int {
        var key = of(fromMs, timeZone)
        val target = of(toMs, timeZone)
        if (key == target) return 0
        val step = if (toMs > fromMs) 1 else -1
        var count = 0
        // Bounded walk: calendar days, so DST shifts never miscount.
        while (key != target && count < MAX_WALK) {
            key = addDays(key, step, timeZone)
            count += 1
        }
        return count * step
    }

    private const val MAX_WALK = 100_000

    private fun format(y: Int, m: Int, d: Int): String =
        "${y.toString().padStart(4, '0')}-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
}

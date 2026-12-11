package com.noor.quran.core.data.reminders

import com.noor.quran.core.data.ports.ReminderRequest
import com.noor.quran.core.model.AyahRef
import com.noor.quran.core.model.DayKeys
import com.noor.quran.core.model.ReminderPlan
import com.noor.quran.core.model.Surah
import java.util.Calendar
import java.util.TimeZone

/**
 * Localized notification text. The app fills it from :core:i18n, which
 * :core:data cannot import (core never depends on UI text).
 */
public class ReminderTexts(
    public val dailyTitle: String,
    /** Body of the daily reminder, given the daily goal in minutes. */
    public val dailyBody: (Int) -> String,
    public val verseTitle: String,
    /** Body of a Verse of the Day, given the surah name and "surah:ayah". */
    public val verseBody: (surahName: String, ref: String) -> String,
)

/**
 * Turns a [ReminderPlan] into the exact notifications to schedule (iOS
 * `ReminderPlanner`). Pure, so it is tested without the system.
 */
public object ReminderPlanner {
    public const val DAILY_ID: String = "noor.reminder.daily"
    public const val VERSE_PREFIX: String = "noor.reminder.verse."

    /** 30 verses + 1 daily: the same window as iOS. */
    public const val DEFAULT_DAYS: Int = 30

    public fun requests(
        plan: ReminderPlan,
        dailyMinutes: Int,
        nowMs: Long,
        timeZone: TimeZone,
        surahs: List<Surah>,
        texts: ReminderTexts,
        days: Int = DEFAULT_DAYS,
    ): List<ReminderRequest> {
        val result = mutableListOf<ReminderRequest>()
        if (plan.dailyReminderOn) {
            result += ReminderRequest(
                id = DAILY_ID,
                title = texts.dailyTitle,
                body = texts.dailyBody(dailyMinutes),
                hour = plan.hour,
                minute = plan.minute,
            )
        }
        if (!plan.verseOfDayOn || days <= 0) return result

        val names = surahs.associate { it.number to it.nameTransliterated }
        val todayKey = DayKeys.of(nowMs, timeZone)
        val firstDay = if (isPast(plan.hour, plan.minute, nowMs, timeZone)) 1 else 0
        val startIndex = VerseOfTheDay.dayIndex(nowMs, timeZone)
        for (offset in firstDay until firstDay + days) {
            val ayah = VerseOfTheDay.ayah(startIndex + offset, surahs) ?: continue
            val dayKey = DayKeys.addDays(todayKey, offset, timeZone)
            result += ReminderRequest(
                id = VERSE_PREFIX + dayKey,
                title = texts.verseTitle,
                body = texts.verseBody(names[ayah.surah] ?: ayah.surah.toString(), ayah.toString()),
                hour = plan.hour,
                minute = plan.minute,
                dayKey = dayKey,
                ayah = ayah,
            )
        }
        return result
    }

    /** True when today's [hour]:[minute] has already gone by, so today's verse would never fire. */
    internal fun isPast(hour: Int, minute: Int, nowMs: Long, timeZone: TimeZone): Boolean {
        val c = Calendar.getInstance(timeZone).apply { timeInMillis = nowMs }
        return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE) >= hour * 60 + minute
    }
}

/**
 * Picks the Verse of the Day with a fixed rule, so it works offline and is
 * the same for every reader (iOS, Android, web) on the same local day:
 *
 *     index = splitmix64(days since 2026-01-01) mod 6236
 *
 * mapped to surah:ayah through the ayah counts.
 */
public object VerseOfTheDay {
    /** Day 0 of the rule. Changing it changes every reader's verse. */
    private const val EPOCH_KEY = "2026-01-01"

    /** Whole local days from the epoch to [nowMs]. Can be negative. */
    public fun dayIndex(nowMs: Long, timeZone: TimeZone): Int {
        val epochMs = DayKeys.startMs(EPOCH_KEY, timeZone) ?: return 0
        return DayKeys.daysBetween(epochMs, nowMs, timeZone)
    }

    public fun ayah(nowMs: Long, timeZone: TimeZone, surahs: List<Surah>): AyahRef? =
        ayah(dayIndex(nowMs, timeZone), surahs)

    /** O(114) walk over the ayah counts. Null only when [surahs] is empty. */
    public fun ayah(day: Int, surahs: List<Surah>): AyahRef? {
        val ordered = surahs.sortedBy { it.number }
        val total = ordered.sumOf { it.ayahCount.coerceAtLeast(0) }
        if (total <= 0) return null
        var remaining = java.lang.Long.remainderUnsigned(splitmix64(day.toLong()), total.toLong()).toInt()
        for (surah in ordered) {
            if (surah.ayahCount <= 0) continue
            if (remaining < surah.ayahCount) return AyahRef(surah.number, remaining + 1)
            remaining -= surah.ayahCount
        }
        return null
    }

    /** Steele, Lea, Flood 2014. Kotlin Long arithmetic wraps like Swift's &+ and &*. */
    internal fun splitmix64(seed: Long): Long {
        var z = seed + -0x61c8864680b583ebL
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31)
    }
}

package com.noor.quran.core.model

import java.util.TimeZone
import kotlin.math.ceil

/** A saved ayah on the device (task 013, iOS `Bookmark`). Never uploaded. */
public data class Bookmark(
    val ayah: AyahRef,
    val note: String = "",
    val tags: List<String> = emptyList(),
    val createdAtMs: Long = System.currentTimeMillis(),
) {
    public companion object {
        /** Same limit as the web (`lib/reader/bookmarks.ts`). */
        public const val MAX_COUNT: Int = 500
    }
}

/** The 501st bookmark: the screen shows `saved.limit`. */
public class BookmarkLimitReachedException : Exception("At most ${Bookmark.MAX_COUNT} bookmarks")

public enum class RamadanUnit(public val rawValue: String) {
    PAGES("pages"),
    JUZ("juz"),
    ;

    public companion object {
        public fun fromRaw(value: String?): RamadanUnit = entries.firstOrNull { it.rawValue == value } ?: PAGES
    }
}

/** Pages read against the Ramadan plan (task 021). */
public data class ReadingEvent(val pagesRead: Int, val atMs: Long = System.currentTimeMillis())

/** On-device Ramadan reading plan with Madani 604-page mushaf math (iOS `RamadanPlan`). */
public class RamadanPlan(
    khatmTarget: Int = 1,
    totalDays: Int = 30,
    public val unit: RamadanUnit = RamadanUnit.PAGES,
    public val startDateMs: Long = System.currentTimeMillis(),
    pagesCompleted: Int = 0,
    sessionsPerDay: Int = 5,
) {
    public val khatmTarget: Int = khatmTarget.coerceIn(1, 5)
    public val totalDays: Int = totalDays.coerceIn(1, 30)
    public val pagesCompleted: Int = pagesCompleted.coerceAtLeast(0)
    public val sessionsPerDay: Int = sessionsPerDay.coerceIn(1, 6)

    public val totalPagesTarget: Int get() = MADANI_TOTAL_PAGES * khatmTarget
    public val pagesPerDay: Int get() = ceil(totalPagesTarget.toDouble() / totalDays).toInt()
    public val pagesPerSession: Int get() = ceil(pagesPerDay.toDouble() / sessionsPerDay).toInt()
    public val pagesRemaining: Int get() = (totalPagesTarget - pagesCompleted).coerceAtLeast(0)
    public val progressFraction: Double
        get() = if (totalPagesTarget <= 0) 0.0 else minOf(1.0, pagesCompleted.toDouble() / totalPagesTarget)
    public val currentPageInMushaf: Int get() = minOf(MADANI_TOTAL_PAGES, (pagesCompleted % MADANI_TOTAL_PAGES) + 1)
    public val currentJuz: Int get() = ceil(currentPageInMushaf / PAGES_PER_JUZ).toInt().coerceIn(1, 30)

    /** Day of the plan, 1-based and clamped to [totalDays]. Local calendar days. */
    public fun currentDay(nowMs: Long = System.currentTimeMillis(), timeZone: TimeZone = TimeZone.getDefault()): Int =
        (DayKeys.daysBetween(startDateMs, nowMs, timeZone) + 1).coerceIn(1, totalDays)

    public fun daysRemaining(nowMs: Long = System.currentTimeMillis(), timeZone: TimeZone = TimeZone.getDefault()): Int =
        (totalDays - currentDay(nowMs, timeZone) + 1).coerceAtLeast(0)

    public fun copy(
        khatmTarget: Int = this.khatmTarget,
        totalDays: Int = this.totalDays,
        unit: RamadanUnit = this.unit,
        startDateMs: Long = this.startDateMs,
        pagesCompleted: Int = this.pagesCompleted,
        sessionsPerDay: Int = this.sessionsPerDay,
    ): RamadanPlan = RamadanPlan(khatmTarget, totalDays, unit, startDateMs, pagesCompleted, sessionsPerDay)

    override fun equals(other: Any?): Boolean = other is RamadanPlan &&
        khatmTarget == other.khatmTarget && totalDays == other.totalDays && unit == other.unit &&
        startDateMs == other.startDateMs && pagesCompleted == other.pagesCompleted && sessionsPerDay == other.sessionsPerDay

    override fun hashCode(): Int =
        listOf(khatmTarget, totalDays, unit, startDateMs, pagesCompleted, sessionsPerDay).hashCode()

    public companion object {
        public const val MADANI_TOTAL_PAGES: Int = 604
        private const val PAGES_PER_JUZ = 20.13
    }
}

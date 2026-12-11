package com.noor.quran.core.data

import com.noor.quran.core.data.adapters.BundledSurahCatalog
import com.noor.quran.core.data.reminders.ReminderPlanner
import com.noor.quran.core.data.reminders.ReminderTexts
import com.noor.quran.core.data.reminders.VerseOfTheDay
import com.noor.quran.core.model.ReminderPlan
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

/** Ports iOS VerseOfTheDayTests and ReminderPlannerTests. */
class RemindersTest {
    private val utc = TimeZone.getTimeZone("UTC")
    private val texts = ReminderTexts(
        dailyTitle = "Keep your streak",
        dailyBody = { "$it minutes" },
        verseTitle = "Verse of the Day",
        verseBody = { name, ref -> "$name $ref" },
    )

    private fun at(y: Int, m: Int, d: Int, h: Int = 12, min: Int = 0, zone: TimeZone = utc): Long =
        Calendar.getInstance(zone).apply {
            clear()
            set(y, m - 1, d, h, min)
        }.timeInMillis

    @Test
    fun epochIsDayZero() {
        assertEquals(0, VerseOfTheDay.dayIndex(at(2026, 1, 1), utc))
        assertEquals(1, VerseOfTheDay.dayIndex(at(2026, 1, 2, 0), utc))
        assertEquals(-1, VerseOfTheDay.dayIndex(at(2025, 12, 31, 23), utc))
    }

    @Test
    fun sameLocalDayGivesSameAyah() = runTest {
        val dhaka = TimeZone.getTimeZone("Asia/Dhaka")
        val list = BundledSurahCatalog().list()
        val morning = VerseOfTheDay.ayah(at(2026, 3, 10, 6, zone = dhaka), dhaka, list)
        val night = VerseOfTheDay.ayah(at(2026, 3, 10, 23, zone = dhaka), dhaka, list)
        assertNotNull(morning)
        assertEquals(morning, night)
    }

    @Test
    fun everyPickIsARealAyah() = runTest {
        val list = BundledSurahCatalog().list()
        val counts = list.associate { it.number to it.ayahCount }
        for (day in -50 until 400) {
            val ayah = checkNotNull(VerseOfTheDay.ayah(day, list)) { "no ayah for day $day" }
            assertTrue(ayah.ayah <= (counts[ayah.surah] ?: 0))
        }
    }

    @Test
    fun neighbouringDaysDiffer() = runTest {
        val list = BundledSurahCatalog().list()
        assertTrue((0 until 30).mapNotNull { VerseOfTheDay.ayah(it, list) }.toSet().size > 25)
    }

    @Test
    fun emptyCatalogGivesNothing() {
        assertNull(VerseOfTheDay.ayah(3, emptyList()))
    }

    @Test
    fun splitmixMatchesTheReferenceVector() {
        // splitmix64(0) from the published reference implementation; iOS computes the same.
        assertEquals(java.lang.Long.parseUnsignedLong("16294208416658607535"), VerseOfTheDay.splitmix64(0))
    }

    @Test
    fun nothingWhenAllOff() = runTest {
        val out = ReminderPlanner.requests(ReminderPlan(), 10, at(2026, 5, 4, 5), utc, BundledSurahCatalog().list(), texts)
        assertTrue(out.isEmpty())
    }

    @Test
    fun dailyOnlyRepeats() = runTest {
        val plan = ReminderPlan(dailyReminderOn = true, hour = 6, minute = 30)
        val out = ReminderPlanner.requests(plan, 15, at(2026, 5, 4, 5), utc, BundledSurahCatalog().list(), texts)
        assertEquals(1, out.size)
        assertEquals(ReminderPlanner.DAILY_ID, out[0].id)
        assertTrue(out[0].repeatsDaily)
        assertEquals("15 minutes", out[0].body)
        assertEquals(6, out[0].hour)
        assertEquals(30, out[0].minute)
    }

    @Test
    fun versesStartTodayBeforeTheTime() = runTest {
        val plan = ReminderPlan(hour = 6, minute = 30, verseOfDayOn = true)
        val out = ReminderPlanner.requests(plan, 10, at(2026, 5, 4, 5), utc, BundledSurahCatalog().list(), texts)
        assertEquals(ReminderPlanner.DEFAULT_DAYS, out.size)
        assertEquals("noor.reminder.verse.2026-05-04", out.first().id)
        assertTrue(out.all { !it.repeatsDaily && it.ayah != null })
        assertEquals(out.size, out.map { it.id }.toSet().size)
    }

    @Test
    fun versesStartTomorrowAfterTheTime() = runTest {
        val plan = ReminderPlan(hour = 6, minute = 30, verseOfDayOn = true)
        val out = ReminderPlanner.requests(plan, 10, at(2026, 5, 4, 7), utc, BundledSurahCatalog().list(), texts)
        assertEquals("noor.reminder.verse.2026-05-05", out.first().id)
    }

    @Test
    fun verseMatchesTheRule() = runTest {
        val list = BundledSurahCatalog().list()
        val plan = ReminderPlan(hour = 6, minute = 30, verseOfDayOn = true)
        val first = ReminderPlanner.requests(plan, 10, at(2026, 5, 4, 5), utc, list, texts, days = 1).first()
        assertEquals(VerseOfTheDay.ayah(at(2026, 5, 4, 12), utc, list), first.ayah)
        assertTrue(first.body.endsWith(first.ayah.toString()))
    }

    @Test
    fun staysUnderTheSystemLimit() = runTest {
        val plan = ReminderPlan(dailyReminderOn = true, verseOfDayOn = true)
        val out = ReminderPlanner.requests(plan, 10, at(2026, 5, 4, 5), utc, BundledSurahCatalog().list(), texts)
        assertTrue(out.size <= 64)
    }
}

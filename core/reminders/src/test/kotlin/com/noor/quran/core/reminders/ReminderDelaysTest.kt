package com.noor.quran.core.reminders

import com.noor.quran.core.data.ports.ReminderRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ReminderDelaysTest {
    private val utc = TimeZone.getTimeZone("UTC")
    private val minute = 60_000L
    private val hour = 60 * minute

    private fun at(d: Int, h: Int, m: Int = 0): Long = Calendar.getInstance(utc).apply {
        clear()
        set(2026, Calendar.MAY, d, h, m)
    }.timeInMillis

    @Test
    fun dailyBeforeTheTimeFiresToday() {
        val daily = ReminderRequest("d", "t", "b", hour = 6, minute = 30)
        assertEquals(90 * minute, ReminderDelays.untilFirstFire(daily, at(4, 5, 0), utc))
    }

    @Test
    fun dailyAfterTheTimeFiresTomorrow() {
        val daily = ReminderRequest("d", "t", "b", hour = 6, minute = 30)
        assertEquals(23 * hour + 30 * minute, ReminderDelays.untilFirstFire(daily, at(4, 7, 0), utc))
    }

    @Test
    fun oneOffFiresOnItsDayAndPastOnesAreSkipped() {
        val verse = ReminderRequest("v", "t", "b", hour = 6, minute = 30, dayKey = "2026-05-05")
        assertEquals(25 * hour + 30 * minute, ReminderDelays.untilFirstFire(verse, at(4, 5, 0), utc))
        assertNull(ReminderDelays.untilFirstFire(verse, at(5, 7, 0), utc))
    }
}

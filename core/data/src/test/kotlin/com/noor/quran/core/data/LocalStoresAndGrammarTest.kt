package com.noor.quran.core.data

import com.noor.quran.core.data.adapters.FileActivityStore
import com.noor.quran.core.data.adapters.FileBookmarkStore
import com.noor.quran.core.data.adapters.FileLikeStore
import com.noor.quran.core.data.adapters.FileRamadanPlanStore
import com.noor.quran.core.data.adapters.FileReaderProfileStore
import com.noor.quran.core.data.adapters.InMemoryFeedbackSender
import com.noor.quran.core.data.adapters.StaticWordByWordReader
import com.noor.quran.core.data.ports.DataUnavailableException
import com.noor.quran.core.data.ports.QuranDataFiles
import com.noor.quran.core.model.ActivityEvent
import com.noor.quran.core.model.ArabicLevel
import com.noor.quran.core.model.AyahRef
import com.noor.quran.core.model.Bookmark
import com.noor.quran.core.model.BookmarkLimitReachedException
import com.noor.quran.core.model.FeedbackArea
import com.noor.quran.core.model.FeedbackInput
import com.noor.quran.core.model.FeedbackType
import com.noor.quran.core.model.RamadanPlan
import com.noor.quran.core.model.RamadanUnit
import com.noor.quran.core.model.ReaderGreeting
import com.noor.quran.core.model.ReaderProfile
import com.noor.quran.core.model.ReadingEvent
import com.noor.quran.core.model.ReadingGoal
import com.noor.quran.core.model.ReminderPlan
import com.noor.quran.core.storage.InMemoryFileStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.util.TimeZone

/** Ports iOS ActivityRamadanFeedbackTests, TafseerAndBookmarkTests (bookmarks) and ReaderProfileTests. */
class LocalStoresAndGrammarTest {
    private val utc = TimeZone.getTimeZone("UTC")
    private val day = 86_400_000L
    private val noonMay4 = 1_777_896_000_000L // 2026-05-04T12:00Z

    @Test
    fun bookmarkToggleTwiceRemovesAndSurvivesReload() = runTest {
        val backing = InMemoryFileStore()
        val ref = AyahRef(2, 255)
        FileBookmarkStore(backing, clockMs = { 1_000L }).toggle(ref)

        val reloaded = FileBookmarkStore(backing)
        assertEquals(listOf(ref), reloaded.all().first().map { it.ayah })
        reloaded.toggle(ref)
        assertTrue(reloaded.all().first().isEmpty())
    }

    @Test
    fun bookmarkNotesAndTagsUpdateInPlaceNewestFirst() = runTest {
        val store = FileBookmarkStore(InMemoryFileStore())
        store.toggle(AyahRef(1, 1))
        store.toggle(AyahRef(1, 2))
        store.update(Bookmark(AyahRef(1, 1), note = "dua", tags = listOf("fatihah"), createdAtMs = 5))

        val all = store.all().first()
        assertEquals(listOf(AyahRef(1, 2), AyahRef(1, 1)), all.map { it.ayah })
        assertEquals("dua", all[1].note)
        assertEquals(listOf("fatihah"), all[1].tags)
    }

    @Test
    fun the501stBookmarkIsRefused() = runTest {
        val store = FileBookmarkStore(InMemoryFileStore())
        var added = 0
        outer@ for (surah in 2..114) {
            for (ayah in 1..5) {
                if (added == Bookmark.MAX_COUNT) break@outer
                store.toggle(AyahRef(surah, ayah))
                added += 1
            }
        }
        try {
            store.toggle(AyahRef(1, 7))
            fail("expected the limit")
        } catch (_: BookmarkLimitReachedException) {
            assertEquals(Bookmark.MAX_COUNT, store.all().first().size)
        }
    }

    @Test
    fun likeStoreTogglesAndPersists() = runTest {
        val backing = InMemoryFileStore()
        val ref = AyahRef(36, 1)
        assertTrue(FileLikeStore(backing).toggle(ref))
        val reloaded = FileLikeStore(backing)
        assertEquals(setOf(ref), reloaded.all().first())
        assertFalse(reloaded.toggle(ref))
    }

    @Test
    fun activityLogTracksStreakTotalsAndRecentSurahs() = runTest {
        val store = FileActivityStore(InMemoryFileStore(), timeZone = { utc })
        store.record(ActivityEvent(surah = 1, ayatCount = 7, minutes = 5, atMs = noonMay4 - day))
        store.record(ActivityEvent(surah = 112, ayatCount = 4, minutes = 10, isPractice = true, atMs = noonMay4))

        val log = store.log().first()
        val stats = log.stats(noonMay4, utc)
        assertEquals(10, stats.todayMinutes)
        assertEquals(15, stats.totalMinutes)
        assertEquals(11, stats.totalAyat)
        assertEquals(1, stats.totalPracticeSessions)
        assertEquals(2, stats.currentStreak)
        assertEquals(2, stats.longestStreak)
        assertEquals(listOf(112, 1), log.recentSurahs)
        assertEquals(7, stats.lastSevenDays.size)
        assertEquals("2026-05-04", stats.lastSevenDays.last().dayKey)
    }

    @Test
    fun streakSurvivesTodayNotReadYetButBreaksOnAGap() = runTest {
        val store = FileActivityStore(InMemoryFileStore(), timeZone = { utc })
        store.record(ActivityEvent(surah = 1, ayatCount = 1, minutes = 1, atMs = noonMay4 - day))
        assertEquals(1, store.log().first().stats(noonMay4, utc).currentStreak)
        assertEquals(0, store.log().first().stats(noonMay4 + day, utc).currentStreak)
    }

    @Test
    fun dailyGoalIsClampedAndClearKeepsIt() = runTest {
        val store = FileActivityStore(InMemoryFileStore())
        store.setDailyGoal(1_000)
        assertEquals(180, store.log().first().dailyGoalMinutes)
        store.record(ActivityEvent(surah = 2, ayatCount = 3, minutes = 4))
        store.clear()
        val log = store.log().first()
        assertEquals(180, log.dailyGoalMinutes)
        assertTrue(log.days.isEmpty())
    }

    @Test
    fun ramadanPlanComputesDailyPagesAndRecordsProgress() = runTest {
        val plan = RamadanPlan(khatmTarget = 1, totalDays = 30, unit = RamadanUnit.PAGES, sessionsPerDay = 5)
        assertEquals(604, plan.totalPagesTarget)
        assertEquals(21, plan.pagesPerDay)
        assertEquals(5, plan.pagesPerSession)

        val backing = InMemoryFileStore()
        val store = FileRamadanPlanStore(backing)
        store.save(plan)
        store.record(ReadingEvent(pagesRead = 21))
        val updated = FileRamadanPlanStore(backing).plan.first()
        assertEquals(21, updated?.pagesCompleted)
        assertEquals(583, updated?.pagesRemaining)
    }

    @Test
    fun ramadanRecordWithoutAPlanDoesNothing() = runTest {
        val store = FileRamadanPlanStore(InMemoryFileStore())
        store.record(ReadingEvent(pagesRead = 10))
        assertNull(store.plan.first())
    }

    @Test
    fun feedbackValidationCapsLengthAndSendsValidInput() = runTest {
        assertFalse(FeedbackInput(5, FeedbackType.IDEA, FeedbackArea.READER, "   ", pagePath = "dashboard").isValid)
        assertFalse(FeedbackInput(5, FeedbackType.BUG, FeedbackArea.READER, "a".repeat(1001), pagePath = "dashboard").isValid)
        val valid = FeedbackInput(9, FeedbackType.PRAISE, FeedbackArea.AI_PRACTICE, "Great app!", pagePath = "profile")
        assertTrue(valid.isValid)
        assertEquals(5, valid.rating)

        val sender = InMemoryFeedbackSender()
        assertTrue(sender.send(valid).isSuccess)
        assertEquals(1, sender.sent.size)
    }

    @Test
    fun profileCleansNameAndClampsReminderTime() {
        assertEquals("Amina", ReaderProfile.cleanName("  Amina \n"))
        assertNull(ReaderProfile.cleanName("   "))
        assertEquals("Ali", ReaderProfile.cleanName("A\u0007li"))
        assertEquals(ReaderProfile.MAX_NAME_LENGTH, ReaderProfile.cleanName("x".repeat(100))?.length)
        val plan = ReminderPlan(hour = 30, minute = -5)
        assertEquals(23, plan.hour)
        assertEquals(0, plan.minute)
    }

    @Test
    fun profileRoundTripsAndSurvivesBadData() = runTest {
        val backing = InMemoryFileStore()
        val profile = ReaderProfile(
            firstName = "Yusuf", greeting = ReaderGreeting.BROTHER, goals = setOf(ReadingGoal.RECITE, ReadingGoal.DAILY),
            arabicLevel = ArabicLevel.SLOW, dailyMinutes = 15,
            reminders = ReminderPlan(dailyReminderOn = true, hour = 5, minute = 45, verseOfDayOn = true),
        )
        FileReaderProfileStore(backing).save(profile)
        assertEquals(profile, FileReaderProfileStore(backing).current())

        backing.write("user/profile.v1.json", """{"firstName": 3, "goals": ["recite"]}""".encodeToByteArray(), null)
        // A wrong type makes the whole file unreadable: the store falls back to an empty profile, never crashes.
        assertEquals(ReaderProfile.EMPTY, FileReaderProfileStore(backing).current())

        backing.write("user/profile.v1.json", """{"goals": ["recite", "unknown"], "arabicLevel": "x"}""".encodeToByteArray(), null)
        val decoded = FileReaderProfileStore(backing).current()
        assertEquals(setOf(ReadingGoal.RECITE), decoded.goals)
        assertNull(decoded.arabicLevel)
        assertEquals(ReminderPlan(), decoded.reminders)
    }

    @Test
    fun staticWordByWordReaderDecodesGrammar() = runTest {
        val fakeFiles = object : QuranDataFiles {
            override suspend fun get(path: String): ByteArray {
                if (path == "words/grammar/112.json") {
                    return """
                        {"surah":112,"ayat":[{"ayah":1,"words":[[{"root":"قول","lemma":"قال","stem":"قل"}]]}]}
                    """.trimIndent().encodeToByteArray()
                }
                throw DataUnavailableException(path)
            }
        }
        val grammar = StaticWordByWordReader(fakeFiles).grammar(112)
        assertEquals(1, grammar.size)
        assertEquals("قول", grammar[0].words[0][0].root)
        assertEquals("قال", grammar[0].words[0][0].lemma)
        assertEquals("قل", grammar[0].words[0][0].stem)
    }
}

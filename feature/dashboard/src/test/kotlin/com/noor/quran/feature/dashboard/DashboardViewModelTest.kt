package com.noor.quran.feature.dashboard

import com.noor.quran.core.data.ports.ActivityStore
import com.noor.quran.core.data.ports.RamadanPlanStore
import com.noor.quran.core.model.ActivityEvent
import com.noor.quran.core.model.ActivityLog
import com.noor.quran.core.model.RamadanPlan
import com.noor.quran.core.model.ReadingEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {
    private class FakeActivityStore : ActivityStore {
        val state = MutableStateFlow(ActivityLog())
        override fun log(): Flow<ActivityLog> = state

        override suspend fun record(event: ActivityEvent) = state.update { it.recording(event) }

        override suspend fun setDailyGoal(minutes: Int) =
            state.update { it.copy(dailyGoalMinutes = ActivityLog.clampGoal(minutes)) }

        override suspend fun clear() = state.update { ActivityLog(dailyGoalMinutes = it.dailyGoalMinutes) }
    }

    private class FakeRamadanStore : RamadanPlanStore {
        override val plan = MutableStateFlow<RamadanPlan?>(null)

        override suspend fun save(plan: RamadanPlan) {
            this.plan.value = plan
        }

        override suspend fun record(event: ReadingEvent) {
            plan.update { it?.copy(pagesCompleted = minOf(it.totalPagesTarget, it.pagesCompleted + event.pagesRead)) }
        }
    }

    private val now = System.currentTimeMillis()
    private val dayMs = 24L * 60 * 60 * 1000

    @Before fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun startsEmptyWithTheDefaultGoalAndNoPlan() = runTest {
        val vm = DashboardViewModel(FakeActivityStore(), FakeRamadanStore(), clock = { now })
        advanceUntilIdle()
        val state = vm.uiState.value
        assertEquals(0, state.stats.todayMinutes)
        assertEquals(ActivityLog.DEFAULT_DAILY_GOAL_MINUTES, state.stats.dailyGoalMinutes)
        assertEquals(7, state.stats.lastSevenDays.size)
        assertNull(state.ramadanPlan)
    }

    // Same numbers as iOS ActivityRamadanFeedbackTests.activityLogTracksStreakAndTotals.
    @Test fun showsStreaksAndTotalsFromTheActivityLog() = runTest {
        val activity = FakeActivityStore()
        activity.record(ActivityEvent(surah = 1, ayatCount = 7, minutes = 5, atMs = now - dayMs))
        activity.record(ActivityEvent(surah = 112, ayatCount = 4, minutes = 10, isPractice = true, atMs = now))
        val vm = DashboardViewModel(activity, FakeRamadanStore(), clock = { now })
        advanceUntilIdle()

        val stats = vm.uiState.value.stats
        assertEquals(10, stats.todayMinutes)
        assertEquals(15, stats.totalMinutes)
        assertEquals(11, stats.totalAyat)
        assertEquals(1, stats.totalPracticeSessions)
        assertEquals(2, stats.currentStreak)
        assertEquals(2, stats.longestStreak)
    }

    @Test fun followsNewActivityWithoutReloading() = runTest {
        val activity = FakeActivityStore()
        val vm = DashboardViewModel(activity, FakeRamadanStore(), clock = { now })
        advanceUntilIdle()
        activity.record(ActivityEvent(surah = 2, ayatCount = 3, minutes = 4, atMs = now))
        advanceUntilIdle()
        assertEquals(4, vm.uiState.value.stats.todayMinutes)
    }

    @Test fun updatingTheDailyGoalIsClampedByTheStoreAndShown() = runTest {
        val vm = DashboardViewModel(FakeActivityStore(), FakeRamadanStore(), clock = { now })
        vm.updateDailyGoal(30)
        advanceUntilIdle()
        assertEquals(30, vm.uiState.value.stats.dailyGoalMinutes)
        vm.updateDailyGoal(1)
        advanceUntilIdle()
        assertEquals(ActivityLog.MIN_DAILY_GOAL, vm.uiState.value.stats.dailyGoalMinutes)
    }

    @Test fun showsTheRamadanPlanAndItsProgress() = runTest {
        val ramadan = FakeRamadanStore()
        val vm = DashboardViewModel(FakeActivityStore(), ramadan, clock = { now })
        ramadan.save(RamadanPlan(khatmTarget = 1, totalDays = 30, sessionsPerDay = 5))
        ramadan.record(ReadingEvent(pagesRead = 21))
        advanceUntilIdle()
        val plan = vm.uiState.value.ramadanPlan
        assertEquals(21, plan?.pagesCompleted)
        assertEquals(604, plan?.totalPagesTarget)
    }
}

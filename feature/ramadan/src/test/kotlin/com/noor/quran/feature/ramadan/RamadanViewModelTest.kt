package com.noor.quran.feature.ramadan

import com.noor.quran.core.data.ports.RamadanPlanStore
import com.noor.quran.core.model.RamadanPlan
import com.noor.quran.core.model.RamadanUnit
import com.noor.quran.core.model.ReadingEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RamadanViewModelTest {
    private class FakeStore(initial: RamadanPlan? = null, private val failWrites: Boolean = false) : RamadanPlanStore {
        override val plan = MutableStateFlow(initial)
        var saves = 0

        override suspend fun save(plan: RamadanPlan) {
            if (failWrites) error("disk full")
            saves += 1
            this.plan.value = plan
        }

        override suspend fun record(event: ReadingEvent) {
            if (failWrites) error("disk full")
            plan.update { it?.copy(pagesCompleted = minOf(it.totalPagesTarget, it.pagesCompleted + event.pagesRead)) }
        }
    }

    private val now = 1_700_000_000_000L

    @Before fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel(store: RamadanPlanStore) =
        RamadanViewModel(store, clock = { now }).also { advanceUntilIdle() }

    @Test fun withoutAPlanShowsTheSetupFormWithIosDefaults() = runTest {
        val state = viewModel(FakeStore()).uiState.value
        assertTrue(state.isLoaded)
        assertNull(state.plan)
        assertFalse(state.showsActivePlan)
        assertEquals(1, state.draftKhatmTarget)
        assertEquals(30, state.draftTotalDays)
        assertEquals(RamadanUnit.PAGES, state.draftUnit)
        assertEquals(5, state.draftSessionsPerDay)
        // iOS ramadanPlanComputesDailyPagesAndRecordsProgress: 604 pages over 30 days in 5 sessions.
        assertEquals(21, state.draftPreview.pagesPerDay)
        assertEquals(5, state.draftPreview.pagesPerSession)
    }

    @Test fun aSavedPlanFillsTheDraftsAndShowsTheActivePlan() = runTest {
        val saved = RamadanPlan(khatmTarget = 2, totalDays = 20, unit = RamadanUnit.JUZ, startDateMs = now, sessionsPerDay = 3)
        val state = viewModel(FakeStore(saved)).uiState.value
        assertTrue(state.showsActivePlan)
        assertEquals(2, state.draftKhatmTarget)
        assertEquals(20, state.draftTotalDays)
        assertEquals(RamadanUnit.JUZ, state.draftUnit)
        assertEquals(3, state.draftSessionsPerDay)
        assertEquals(20, state.daysRemaining)
    }

    @Test fun draftsStayInsideTheStepperRanges() = runTest {
        val vm = viewModel(FakeStore())
        vm.setDraftKhatmTarget(9)
        vm.setDraftTotalDays(3)
        vm.setDraftSessionsPerDay(0)
        val state = vm.uiState.value
        assertEquals(5, state.draftKhatmTarget)
        assertEquals(10, state.draftTotalDays)
        assertEquals(1, state.draftSessionsPerDay)
    }

    @Test fun savingANewPlanStartsTodayWithNoPagesRead() = runTest {
        val store = FakeStore()
        val vm = viewModel(store)
        vm.setDraftKhatmTarget(2)
        vm.savePlan()
        advanceUntilIdle()
        val plan = vm.uiState.value.plan
        assertEquals(1, store.saves)
        assertEquals(2, plan?.khatmTarget)
        assertEquals(now, plan?.startDateMs)
        assertEquals(0, plan?.pagesCompleted)
        assertTrue(vm.uiState.value.showsActivePlan)
    }

    @Test fun reviewingAPlanKeepsItsStartDayAndProgress() = runTest {
        val start = now - 5L * 24 * 60 * 60 * 1000
        val vm = viewModel(FakeStore(RamadanPlan(startDateMs = start, pagesCompleted = 40)))
        vm.startEditing()
        assertFalse(vm.uiState.value.showsActivePlan)
        vm.setDraftTotalDays(25)
        vm.savePlan()
        advanceUntilIdle()
        val state = vm.uiState.value
        assertFalse(state.isEditingPlan)
        assertEquals(start, state.plan?.startDateMs)
        assertEquals(40, state.plan?.pagesCompleted)
        assertEquals(25, state.plan?.totalDays)
    }

    @Test fun loggingPagesAddsToTheSavedPlan() = runTest {
        val vm = viewModel(FakeStore(RamadanPlan(startDateMs = now)))
        vm.logPages(21)
        advanceUntilIdle()
        assertEquals(21, vm.uiState.value.plan?.pagesCompleted)
        assertEquals(583, vm.uiState.value.plan?.pagesRemaining)
        assertEquals(3, vm.uiState.value.progressPercent)
    }

    @Test fun aFailedWriteStillShowsTheNewPlanLikeIos() = runTest {
        val vm = viewModel(FakeStore(failWrites = true))
        vm.savePlan()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.showsActivePlan)
        vm.logPages(5)
        advanceUntilIdle()
        assertEquals(0, vm.uiState.value.plan?.pagesCompleted)
    }
}

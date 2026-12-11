package com.noor.quran.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noor.quran.core.data.ports.ActivityStore
import com.noor.quran.core.data.ports.RamadanPlanStore
import com.noor.quran.core.model.ActivityLog
import com.noor.quran.core.model.ActivityStats
import com.noor.quran.core.model.RamadanPlan
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/** What the Dashboard tab draws: today's goal, streaks, the week, and the Ramadan plan if any. */
public data class DashboardUiState(
    val stats: ActivityStats = ActivityLog.EMPTY.stats(),
    val ramadanPlan: RamadanPlan? = null,
)

/**
 * iOS `DashboardViewModel`. Where iOS reloads on appear, this observes both
 * stores, so a session recorded in the reader or a page logged in the Ramadan
 * sheet shows up without a manual refresh. [clock] exists for tests.
 */
public class DashboardViewModel(
    private val activity: ActivityStore,
    ramadan: RamadanPlanStore,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {
    private val state = MutableStateFlow(DashboardUiState(stats = ActivityLog.EMPTY.stats(clock())))
    public val uiState: StateFlow<DashboardUiState> = state.asStateFlow()

    init {
        combine(activity.log(), ramadan.plan) { log, plan ->
            DashboardUiState(stats = log.stats(clock()), ramadanPlan = plan)
        }
            // On-device files: if one is unreadable the tab keeps its last (or empty) numbers.
            .catch { }
            .onEach { state.value = it }
            .launchIn(viewModelScope)
    }

    /** Clamped to 5..180 minutes by the store; the new goal arrives through [uiState]. */
    public fun updateDailyGoal(minutes: Int) {
        viewModelScope.launch {
            try {
                activity.setDailyGoal(minutes)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // iOS ignores a failed write too; the old goal stays on screen.
            }
        }
    }
}

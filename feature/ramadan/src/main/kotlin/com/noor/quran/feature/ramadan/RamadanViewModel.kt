package com.noor.quran.feature.ramadan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noor.quran.core.data.ports.RamadanPlanStore
import com.noor.quran.core.model.RamadanPlan
import com.noor.quran.core.model.RamadanUnit
import com.noor.quran.core.model.ReadingEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The planner sheet: the saved plan (if any) and the setup form's draft values. */
public data class RamadanUiState(
    val plan: RamadanPlan? = null,
    val draftKhatmTarget: Int = 1,
    val draftTotalDays: Int = 30,
    val draftUnit: RamadanUnit = RamadanUnit.PAGES,
    val draftSessionsPerDay: Int = 5,
    val isEditingPlan: Boolean = false,
    /** False until the store answered once, so the sheet never flashes the setup form. */
    val isLoaded: Boolean = false,
    /** Plan days left, counted from today on the device's calendar. */
    val daysRemaining: Int = 0,
) {
    val showsActivePlan: Boolean get() = plan != null && !isEditingPlan

    /** Whole percent of the target read, rounded like iOS `.rounded()`. */
    val progressPercent: Int get() = Math.round((plan?.progressFraction ?: 0.0) * 100).toInt()

    /** The plan the form would save, for its "Each day" / "Today's sessions" preview. */
    val draftPreview: RamadanPlan
        get() = RamadanPlan(
            khatmTarget = draftKhatmTarget,
            totalDays = draftTotalDays,
            unit = draftUnit,
            sessionsPerDay = draftSessionsPerDay,
        )
}

/** iOS `RamadanViewModel`: one port, the on-device plan store. [clock] exists for tests. */
public class RamadanViewModel(
    private val store: RamadanPlanStore,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {
    private val state = MutableStateFlow(RamadanUiState())
    public val uiState: StateFlow<RamadanUiState> = state.asStateFlow()

    init {
        store.plan
            .onEach { plan ->
                state.update { current ->
                    // Like iOS load(): the form starts from the saved plan, once.
                    if (!current.isLoaded && plan != null) {
                        current.copy(
                            plan = plan,
                            draftKhatmTarget = plan.khatmTarget,
                            draftTotalDays = plan.totalDays.coerceIn(DAYS_RANGE),
                            draftUnit = plan.unit,
                            draftSessionsPerDay = plan.sessionsPerDay,
                            isLoaded = true,
                            daysRemaining = plan.daysRemaining(clock()),
                        )
                    } else {
                        current.copy(plan = plan, isLoaded = true, daysRemaining = plan?.daysRemaining(clock()) ?: 0)
                    }
                }
            }
            .catch { state.update { it.copy(isLoaded = true) } }
            .launchIn(viewModelScope)
    }

    public fun setDraftKhatmTarget(value: Int) {
        state.update { it.copy(draftKhatmTarget = value.coerceIn(KHATM_RANGE)) }
    }

    public fun setDraftTotalDays(value: Int) {
        state.update { it.copy(draftTotalDays = value.coerceIn(DAYS_RANGE)) }
    }

    public fun setDraftUnit(unit: RamadanUnit) {
        state.update { it.copy(draftUnit = unit) }
    }

    public fun setDraftSessionsPerDay(value: Int) {
        state.update { it.copy(draftSessionsPerDay = value.coerceIn(SESSIONS_RANGE)) }
    }

    /** "Review my plan": back to the form, prefilled with the current drafts. */
    public fun startEditing() {
        state.update { it.copy(isEditingPlan = true) }
    }

    /** Saves the drafts, keeping the original start day and the pages already read. */
    public fun savePlan() {
        val current = state.value
        val updated = RamadanPlan(
            khatmTarget = current.draftKhatmTarget,
            totalDays = current.draftTotalDays,
            unit = current.draftUnit,
            startDateMs = current.plan?.startDateMs ?: clock(),
            pagesCompleted = current.plan?.pagesCompleted ?: 0,
            sessionsPerDay = current.draftSessionsPerDay,
        )
        // iOS shows the new plan even if the write fails (`try?`); the store re-emits on success.
        state.update { it.copy(plan = updated, isEditingPlan = false, daysRemaining = updated.daysRemaining(clock())) }
        viewModelScope.launch { ignoringFailure { store.save(updated) } }
    }

    /** Adds read pages; the store caps them at the target and the new total arrives through the flow. */
    public fun logPages(count: Int) {
        viewModelScope.launch { ignoringFailure { store.record(ReadingEvent(pagesRead = count, atMs = clock())) } }
    }

    private suspend fun ignoringFailure(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // On-device write failed; the screen keeps what it shows, as iOS does.
        }
    }

    public companion object {
        public val KHATM_RANGE: IntRange = 1..5
        public val DAYS_RANGE: IntRange = 10..30
        public val SESSIONS_RANGE: IntRange = 1..6
    }
}

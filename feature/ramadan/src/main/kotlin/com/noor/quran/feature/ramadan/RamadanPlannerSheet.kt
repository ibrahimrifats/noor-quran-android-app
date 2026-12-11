package com.noor.quran.feature.ramadan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noor.quran.core.design.NoorTheme
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.design.Spacing
import com.noor.quran.core.i18n.R
import com.noor.quran.core.model.RamadanPlan
import com.noor.quran.core.model.RamadanUnit
import com.noor.quran.core.model.ReaderDestination
import kotlinx.coroutines.launch

/**
 * The Ramadan reading planner presented as a full-height sheet, like iOS
 * `.sheet { RamadanPlannerView }`. Shows the setup form until a plan exists,
 * then the active plan; "Review my plan" returns to the form.
 * Opening the reader dismisses the sheet first, then calls [onOpenReader].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun RamadanPlannerSheet(
    viewModel: RamadanViewModel,
    onOpenReader: (ReaderDestination) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    fun hideThen(after: () -> Unit) {
        scope.launch { sheetState.hide() }.invokeOnCompletion { after() }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier,
        containerColor = NoorThemeTokens.colors.groupedBackground,
    ) {
        RamadanPlannerContent(
            state = state,
            actions = RamadanActions(
                onClose = { hideThen(onDismiss) },
                onReviewPlan = viewModel::startEditing,
                onKhatmChange = viewModel::setDraftKhatmTarget,
                onDaysChange = viewModel::setDraftTotalDays,
                onUnitChange = viewModel::setDraftUnit,
                onSessionsChange = viewModel::setDraftSessionsPerDay,
                onSave = viewModel::savePlan,
                onLogPages = viewModel::logPages,
                onOpenReader = { destination ->
                    hideThen {
                        onDismiss()
                        onOpenReader(destination)
                    }
                },
            ),
        )
    }
}

/** Every event the planner sends up; one object keeps the composable signatures short. */
internal class RamadanActions(
    val onClose: () -> Unit,
    val onReviewPlan: () -> Unit,
    val onKhatmChange: (Int) -> Unit,
    val onDaysChange: (Int) -> Unit,
    val onUnitChange: (RamadanUnit) -> Unit,
    val onSessionsChange: (Int) -> Unit,
    val onSave: () -> Unit,
    val onLogPages: (Int) -> Unit,
    val onOpenReader: (ReaderDestination) -> Unit,
)

/** The sheet's inline navigation bar and its body. */
@Composable
internal fun RamadanPlannerContent(state: RamadanUiState, actions: RamadanActions, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        SheetTopBar(
            title = stringResource(R.string.ramadan_title),
            closeLabel = stringResource(R.string.settings_close),
            onClose = actions.onClose,
            trailingLabel = if (state.showsActivePlan) stringResource(R.string.ramadan_reviewPlan) else null,
            onTrailing = actions.onReviewPlan,
        )
        val plan = state.plan
        when {
            !state.isLoaded -> Box(Modifier.fillMaxWidth().heightIn(min = 240.dp))
            plan != null && state.showsActivePlan -> ActivePlanView(
                plan = plan,
                progressPercent = state.progressPercent,
                daysRemaining = state.daysRemaining,
                onLogPages = actions.onLogPages,
                onOpenReader = actions.onOpenReader,
            )
            else -> SetupPlanForm(state = state, actions = actions)
        }
    }
}

/**
 * iOS inline title with a cancellation button at the leading edge and an
 * optional action at the trailing edge. The title wraps instead of clipping.
 */
@Composable
private fun SheetTopBar(
    title: String,
    closeLabel: String,
    onClose: () -> Unit,
    trailingLabel: String?,
    onTrailing: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoorThemeTokens.colors
    // Equal side columns keep the title centred; every label may wrap at large font sizes.
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            TextButton(onClick = onClose) {
                Text(closeLabel, style = GroupedText.body, color = colors.accent)
            }
        }
        Text(
            text = title,
            style = GroupedText.headline,
            color = colors.text,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1.5f).semantics { heading() },
        )
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            if (trailingLabel != null) {
                TextButton(onClick = onTrailing) {
                    Text(trailingLabel, style = GroupedText.body, color = colors.accent, textAlign = TextAlign.End)
                }
            }
        }
    }
}

private val noActions = RamadanActions({}, {}, {}, {}, {}, {}, {}, {}, {})

@Preview
@Composable
private fun RamadanSetupPreview() {
    NoorTheme {
        RamadanPlannerContent(
            state = RamadanUiState(isLoaded = true),
            actions = noActions,
            modifier = Modifier.background(NoorThemeTokens.colors.groupedBackground).fillMaxSize(),
        )
    }
}

@Preview
@Composable
private fun RamadanActivePreview() {
    val plan = RamadanPlan(pagesCompleted = 120)
    NoorTheme(darkTheme = true) {
        RamadanPlannerContent(
            state = RamadanUiState(plan = plan, isLoaded = true, daysRemaining = 18),
            actions = noActions,
            modifier = Modifier.background(NoorThemeTokens.colors.groupedBackground).fillMaxSize(),
        )
    }
}

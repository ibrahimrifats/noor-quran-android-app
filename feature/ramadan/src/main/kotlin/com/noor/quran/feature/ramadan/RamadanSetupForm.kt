package com.noor.quran.feature.ramadan

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.noor.quran.core.design.NoorTheme
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.design.Spacing
import com.noor.quran.core.i18n.R
import com.noor.quran.core.model.RamadanUnit
import kotlin.math.roundToInt

/** iOS `setupPlanView`: a Form with the question, four plan fields, a live preview and Save. */
@Composable
internal fun SetupPlanForm(state: RamadanUiState, actions: RamadanActions, modifier: Modifier = Modifier) {
    val colors = NoorThemeTokens.colors
    val preview = state.draftPreview
    val pages = stringResource(R.string.ramadan_units_pages)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(top = Spacing.lg, bottom = Spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(SectionGap),
    ) {
        GroupedSection(header = null) { SetupHeader() }

        GroupedSection(header = stringResource(R.string.ramadan_yourPlan)) {
            // iOS shows "Nx"; the "x" has no string key yet, so only the number is shown.
            StepperRow(
                label = stringResource(R.string.ramadan_khatmProgress),
                value = state.draftKhatmTarget,
                range = RamadanViewModel.KHATM_RANGE,
                onChange = actions.onKhatmChange,
                valueColor = colors.accent,
            )
            GroupedDivider()
            StepperRow(
                label = stringResource(R.string.ramadan_days),
                value = state.draftTotalDays,
                range = RamadanViewModel.DAYS_RANGE,
                onChange = actions.onDaysChange,
            )
            GroupedDivider()
            UnitPicker(selected = state.draftUnit, onSelect = actions.onUnitChange)
            GroupedDivider()
            StepperRow(
                label = stringResource(R.string.ramadan_sessions),
                value = state.draftSessionsPerDay,
                range = RamadanViewModel.SESSIONS_RANGE,
                onChange = actions.onSessionsChange,
            )
        }

        GroupedSection(header = null) {
            GroupedRow {
                Text(stringResource(R.string.ramadan_eachDay), style = GroupedText.body, color = colors.text, modifier = Modifier.weight(1f))
                Text("${preview.pagesPerDay} $pages", style = GroupedText.headlineNumber, color = colors.accent)
            }
            GroupedDivider()
            GroupedRow {
                Text(stringResource(R.string.ramadan_todaySessions), style = GroupedText.body, color = colors.text, modifier = Modifier.weight(1f))
                Text("${preview.pagesPerSession} $pages", style = GroupedText.bodyNumber, color = colors.muted)
            }
        }

        GroupedSection(header = null) {
            GroupedRow(onClick = actions.onSave) {
                Text(
                    text = stringResource(if (state.plan == null) R.string.ramadan_start else R.string.ramadan_save),
                    style = GroupedText.headline,
                    color = colors.accent,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).padding(vertical = Spacing.xs),
                )
            }
        }
    }
}

@Composable
private fun SetupHeader(modifier: Modifier = Modifier) {
    val colors = NoorThemeTokens.colors
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = Spacing.lg, vertical = 11.dp + Spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Icon(Icons.Filled.NightsStay, contentDescription = null, tint = colors.accent, modifier = Modifier.size(44.dp))
        Text(
            text = stringResource(R.string.ramadan_targetQuestion),
            style = GroupedText.headline,
            color = colors.text,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.ramadan_prepare),
            style = GroupedText.caption,
            color = colors.muted,
            textAlign = TextAlign.Center,
        )
    }
}

/** iOS `Picker(.segmented)` inside a Form row: the label is not shown, only the segments. */
@Composable
private fun UnitPicker(selected: RamadanUnit, onSelect: (RamadanUnit) -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.ramadan_unit)
    val options = listOf(RamadanUnit.PAGES to R.string.ramadan_units_pages, RamadanUnit.JUZ to R.string.ramadan_units_juz)
    SingleChoiceSegmentedButtonRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg, vertical = Spacing.sm)
            .semantics { contentDescription = label },
    ) {
        options.forEachIndexed { index, (unit, textRes) ->
            SegmentedButton(
                selected = selected == unit,
                onClick = { onSelect(unit) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                icon = {},
            ) {
                Text(stringResource(textRes))
            }
        }
    }
}

/**
 * iOS `Stepper` row: label, value, then a "− | +" control. For TalkBack the
 * whole row is one adjustable control (swipe up/down), like VoiceOver's
 * Stepper, so the two glyph buttons need no labels of their own.
 */
@Composable
private fun StepperRow(
    label: String,
    value: Int,
    range: IntRange,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    valueColor: Color = NoorThemeTokens.colors.text,
) {
    val colors = NoorThemeTokens.colors
    GroupedRow(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = label
            stateDescription = value.toString()
            progressBarRangeInfo = ProgressBarRangeInfo(
                current = value.toFloat(),
                range = range.first.toFloat()..range.last.toFloat(),
                steps = (range.last - range.first - 1).coerceAtLeast(0),
            )
            setProgress { target ->
                val next = target.roundToInt().coerceIn(range)
                if (next != value) onChange(next)
                next != value
            }
        },
        verticalPadding = 6.dp,
    ) {
        Text(label, style = GroupedText.body, color = colors.text, modifier = Modifier.weight(1f).clearAndSetSemantics { })
        Text(value.toString(), style = GroupedText.headlineNumber, color = valueColor, modifier = Modifier.clearAndSetSemantics { })
        StepperControl(
            canDecrement = value > range.first,
            canIncrement = value < range.last,
            onDecrement = { onChange(value - 1) },
            onIncrement = { onChange(value + 1) },
        )
    }
}

@Composable
private fun StepperControl(
    canDecrement: Boolean,
    canIncrement: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoorThemeTokens.colors
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surfaceSecondary)
            .clearAndSetSemantics { },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepperHalf(Icons.Filled.Remove, canDecrement, onDecrement)
        VerticalDivider(modifier = Modifier.height(18.dp), color = colors.line)
        StepperHalf(Icons.Filled.Add, canIncrement, onIncrement)
    }
}

@Composable
private fun StepperHalf(
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = NoorThemeTokens.colors
    Box(
        modifier = Modifier
            .width(47.dp)
            .height(32.dp)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (enabled) colors.text else colors.muted.copy(alpha = 0.5f), modifier = Modifier.size(18.dp))
    }
}

@Preview
@Composable
private fun SetupPlanFormPreview() {
    NoorTheme {
        Box(Modifier.background(NoorThemeTokens.colors.groupedBackground)) {
            SetupPlanForm(
                state = RamadanUiState(isLoaded = true),
                actions = RamadanActions({}, {}, {}, {}, {}, {}, {}, {}, {}),
            )
        }
    }
}

package com.noor.quran.feature.ramadan

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.noor.quran.core.design.NoorTheme
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.design.Spacing
import com.noor.quran.core.i18n.R
import com.noor.quran.core.model.RamadanPlan
import com.noor.quran.core.model.ReaderDestination
import com.noor.quran.core.model.ReaderMode

/** iOS `activePlanView`: progress ring and stats, quick page logging, and reader shortcuts. */
@Composable
internal fun ActivePlanView(
    plan: RamadanPlan,
    progressPercent: Int,
    daysRemaining: Int,
    onLogPages: (Int) -> Unit,
    onOpenReader: (ReaderDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoorThemeTokens.colors
    val pages = stringResource(R.string.ramadan_units_pages)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(top = Spacing.lg, bottom = Spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(SectionGap),
    ) {
        GroupedSection(header = null) {
            PlanProgress(plan = plan, progressPercent = progressPercent, daysRemaining = daysRemaining)
        }

        GroupedSection(header = stringResource(R.string.ramadan_todaySessions)) {
            LabelRow(
                icon = Icons.Filled.CheckCircle,
                text = "+${plan.pagesPerSession} $pages",
                tint = colors.accent,
                style = GroupedText.headline,
                onClick = { onLogPages(plan.pagesPerSession) },
            )
            GroupedDivider()
            LabelRow(
                icon = Icons.Filled.Stars,
                text = "+${plan.pagesPerDay} $pages",
                tint = colors.text,
                style = GroupedText.body,
                onClick = { onLogPages(plan.pagesPerDay) },
            )
        }

        GroupedSection(header = null) {
            LabelRow(
                icon = Icons.AutoMirrored.Filled.MenuBook,
                text = stringResource(R.string.surahs_startReading),
                tint = colors.accent,
                style = GroupedText.body,
                onClick = { onOpenReader(ReaderDestination(surahNumber = 1, mode = ReaderMode.READ)) },
            )
            GroupedDivider()
            LabelRow(
                icon = Icons.Filled.Mic,
                text = stringResource(R.string.ramadan_readWithAi),
                tint = colors.accent,
                style = GroupedText.body,
                onClick = { onOpenReader(ReaderDestination(surahNumber = 1, mode = ReaderMode.AI)) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanProgress(plan: RamadanPlan, progressPercent: Int, daysRemaining: Int, modifier: Modifier = Modifier) {
    val colors = NoorThemeTokens.colors
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = Spacing.lg, vertical = 11.dp + Spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(modifier = Modifier.padding(top = Spacing.sm).size(128.dp), contentAlignment = Alignment.Center) {
            Ring(progress = plan.progressFraction.toFloat(), track = colors.subtleTint, arc = colors.accent)
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("$progressPercent%", style = GroupedText.titleBoldNumber, color = colors.text)
                Text("${plan.pagesCompleted} / ${plan.totalPagesTarget}", style = GroupedText.captionNumber, color = colors.muted)
            }
        }
        // Wraps to a second line at large font sizes instead of clipping.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            StatPill(title = stringResource(R.string.ramadan_units_juz), value = plan.currentJuz.toString())
            StatPill(title = stringResource(R.string.ramadan_eachDay), value = plan.pagesPerDay.toString())
            StatPill(title = stringResource(R.string.ramadan_daysLeft), value = daysRemaining.toString())
        }
    }
}

@Composable
private fun StatPill(title: String, value: String, modifier: Modifier = Modifier) {
    val colors = NoorThemeTokens.colors
    Column(
        modifier = modifier
            .widthIn(min = 72.dp)
            .background(colors.groupedBackground, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = Spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(value, style = GroupedText.headlineNumber, color = colors.text)
        Text(title, style = GroupedText.caption2Number, color = colors.muted)
    }
}

/** An iOS `Label` button row: icon and text share the tint. */
@Composable
private fun LabelRow(
    icon: ImageVector,
    text: String,
    tint: Color,
    style: TextStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GroupedRow(modifier = modifier, onClick = onClick, spacing = Spacing.lg) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Text(text, style = style, color = tint, modifier = Modifier.weight(1f))
    }
}

/** A 12dp track with a round-capped arc from 12 o'clock (iOS `Circle().trim` rotated -90°). */
@Composable
private fun Ring(progress: Float, track: Color, arc: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val stroke = 12.dp.toPx()
        val topLeft = Offset(stroke / 2, stroke / 2)
        val arcSize = Size(size.width - stroke, size.height - stroke)
        drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
        if (progress > 0f) {
            drawArc(arc, -90f, 360f * progress.coerceIn(0f, 1f), false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        }
    }
}

@Preview
@Composable
private fun ActivePlanPreview() {
    NoorTheme {
        Box(Modifier.background(NoorThemeTokens.colors.groupedBackground)) {
            ActivePlanView(plan = RamadanPlan(pagesCompleted = 63), progressPercent = 10, daysRemaining = 27, onLogPages = {}, onOpenReader = {})
        }
    }
}

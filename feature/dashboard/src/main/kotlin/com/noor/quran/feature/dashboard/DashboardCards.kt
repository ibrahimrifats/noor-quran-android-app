package com.noor.quran.feature.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.NightsStay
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.design.Spacing
import com.noor.quran.core.i18n.R
import com.noor.quran.core.model.ActivityStats
import com.noor.quran.core.model.DailyActivity
import com.noor.quran.core.model.RamadanPlan

/** Today's ring (minutes against the daily goal) and "Choose a surah". */
@Composable
internal fun TodayGoalCard(stats: ActivityStats, onStartReading: () -> Unit, modifier: Modifier = Modifier) {
    val colors = NoorThemeTokens.colors
    GroupedRow(modifier = modifier, verticalPadding = 11.dp + 6.dp, spacing = Spacing.lg) {
        Box(modifier = Modifier.size(68.dp), contentAlignment = Alignment.Center) {
            ProgressRing(progress = stats.goalProgress.toFloat(), strokeWidthDp = 8, track = colors.subtleTint)
            Text(text = stats.todayMinutes.toString(), style = GroupedText.headlineNumber, color = colors.text)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(stringResource(R.string.dashboard_today), style = GroupedText.headline, color = colors.text)
            Text(
                text = "${stats.todayMinutes} / ${stringResource(R.string.onboarding_daily_minutes, stats.dailyGoalMinutes.toString())}",
                style = GroupedText.subheadlineNumber,
                color = colors.muted,
            )
            Text(
                text = stringResource(R.string.dashboard_startReading),
                style = GroupedText.captionSemibold,
                color = colors.accent,
                modifier = Modifier.padding(top = 2.dp).clickable(role = Role.Button, onClick = onStartReading),
            )
        }
    }
}

/** A circular track with an accent arc from 12 o'clock (iOS `Circle().trim` rotated -90°). */
@Composable
internal fun ProgressRing(progress: Float, strokeWidthDp: Int, track: Color, modifier: Modifier = Modifier) {
    val accent = NoorThemeTokens.colors.accent
    Canvas(modifier = modifier.fillMaxSize()) {
        val stroke = strokeWidthDp.dp.toPx()
        val inset = stroke / 2
        val arcSize = Size(size.width - stroke, size.height - stroke)
        val topLeft = Offset(inset, inset)
        drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
        if (progress > 0f) {
            drawArc(accent, -90f, 360f * progress.coerceIn(0f, 1f), false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        }
    }
}

/** One of the four stat tiles in the 2×2 grid. */
@Composable
internal fun MetricTile(icon: ImageVector, tint: Color, value: String, label: String, modifier: Modifier = Modifier) {
    val colors = NoorThemeTokens.colors
    Column(
        modifier = modifier
            .background(colors.cardBackground, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Text(text = value, style = GroupedText.title2Number, color = colors.text)
        Text(text = label, style = GroupedText.caption, color = colors.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Seven bars, oldest first; the tallest of the goal and the best day fills 76dp. */
@Composable
internal fun WeekBarChart(stats: ActivityStats, modifier: Modifier = Modifier) {
    val colors = NoorThemeTokens.colors
    val maxMinutes = maxOf(stats.dailyGoalMinutes, stats.lastSevenDays.maxOfOrNull(DailyActivity::minutes) ?: 1).coerceAtLeast(1)
    val chartLabel = stringResource(R.string.dashboard_weekChartLabel)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg, vertical = 11.dp + 6.dp)
            .height(100.dp)
            .semantics { contentDescription = chartLabel },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        stats.lastSevenDays.forEach { day ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val ratio = day.minutes.toFloat() / maxMinutes
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(maxOf(8f, ratio * 76f).dp)
                        .background(if (day.minutes > 0) colors.accent else colors.subtleTint, RoundedCornerShape(6.dp)),
                )
                Text(text = day.dayKey.takeLast(2), style = GroupedText.caption2Number, color = colors.muted, maxLines = 1)
            }
        }
    }
}

/** "Your plan" row: progress of the saved plan, or the invitation to make one. */
@Composable
internal fun RamadanPlanRow(plan: RamadanPlan?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = NoorThemeTokens.colors
    GroupedRow(modifier = modifier, onClick = onClick, verticalPadding = 11.dp + Spacing.xs, spacing = 14.dp) {
        Box(
            modifier = Modifier.size(44.dp).background(colors.accent, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.NightsStay, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(26.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(stringResource(R.string.ramadan_yourPlan), style = GroupedText.headline, color = colors.text)
            if (plan != null) {
                Text(
                    text = "${plan.pagesCompleted} / ${plan.totalPagesTarget} ${stringResource(R.string.ramadan_units_pages)} · " +
                        stringResource(R.string.ramadan_juz, plan.currentJuz.toString()),
                    style = GroupedText.captionNumber,
                    color = colors.muted,
                )
            } else {
                Text(
                    text = stringResource(R.string.ramadan_prepare),
                    style = GroupedText.caption,
                    color = colors.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        RowChevron()
    }
}

/** "Give feedback" row that opens the feedback sheet. */
@Composable
internal fun FeedbackRow(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = NoorThemeTokens.colors
    GroupedRow(modifier = modifier, onClick = onClick, verticalPadding = 11.dp + Spacing.xs, spacing = 14.dp) {
        Box(
            modifier = Modifier.size(42.dp).background(colors.subtleTint, RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Forum, contentDescription = null, tint = colors.accent, modifier = Modifier.size(22.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(R.string.feedback_open), style = GroupedText.headline, color = colors.text)
            Text(
                text = stringResource(R.string.feedback_intro),
                style = GroupedText.caption,
                color = colors.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        RowChevron()
    }
}

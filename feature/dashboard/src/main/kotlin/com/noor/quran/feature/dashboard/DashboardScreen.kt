package com.noor.quran.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noor.quran.core.design.NoorTheme
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.design.Spacing
import com.noor.quran.core.i18n.R
import com.noor.quran.core.model.ActivityEvent
import com.noor.quran.core.model.ActivityLog
import com.noor.quran.core.model.RamadanPlan

/**
 * Dashboard tab (iOS `DashboardView`): today's goal ring, four stat tiles,
 * this week's bars, the Ramadan plan card and the feedback card. Everything
 * shown is on-device activity; nothing here talks to a server.
 */
@Composable
public fun DashboardScreen(
    viewModel: DashboardViewModel,
    onOpenRamadan: () -> Unit,
    onOpenFeedback: () -> Unit,
    onStartReading: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DashboardContent(
        state = state,
        onOpenRamadan = onOpenRamadan,
        onOpenFeedback = onOpenFeedback,
        onStartReading = onStartReading,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DashboardContent(
    state: DashboardUiState,
    onOpenRamadan: () -> Unit,
    onOpenFeedback: () -> Unit,
    onStartReading: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoorThemeTokens.colors
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = colors.groupedBackground,
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.tabs_dashboard), fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.groupedBackground,
                    scrolledContainerColor = colors.groupedBackground,
                    titleContentColor = colors.text,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        // Five fixed sections, not a growing list, so a scrolling Column is enough.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(top = Spacing.sm, bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(SectionGap),
        ) {
            GroupedSection(header = null) {
                TodayGoalCard(stats = state.stats, onStartReading = onStartReading)
            }
            GroupedSection(header = null, card = false) {
                MetricGrid(state)
            }
            GroupedSection(header = stringResource(R.string.dashboard_thisWeek)) {
                WeekBarChart(stats = state.stats)
            }
            GroupedSection(header = stringResource(R.string.ramadan_title)) {
                RamadanPlanRow(plan = state.ramadanPlan, onClick = onOpenRamadan)
            }
            GroupedSection(header = stringResource(R.string.feedback_title)) {
                FeedbackRow(onClick = onOpenFeedback)
            }
        }
    }
}

/** iOS two-column `LazyVGrid` with 12pt spacing; four fixed tiles, so plain rows. */
@Composable
private fun MetricGrid(state: DashboardUiState, modifier: Modifier = Modifier) {
    val colors = NoorThemeTokens.colors
    val stats = state.stats
    Column(modifier = modifier.padding(vertical = Spacing.xs), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            MetricTile(
                icon = Icons.Filled.LocalFireDepartment,
                tint = colors.warn,
                value = stats.currentStreak.toString(),
                label = stringResource(R.string.dashboard_currentStreak),
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                icon = Icons.Filled.EmojiEvents,
                tint = colors.gold,
                value = stats.longestStreak.toString(),
                label = stringResource(R.string.dashboard_longestStreak),
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            MetricTile(
                icon = Icons.AutoMirrored.Filled.MenuBook,
                tint = colors.accent,
                value = stats.totalAyat.toString(),
                label = stringResource(R.string.dashboard_ayatRead),
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                icon = Icons.Filled.GraphicEq,
                tint = colors.accent,
                value = stats.totalPracticeSessions.toString(),
                label = stringResource(R.string.dashboard_practice),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Preview
@Composable
private fun DashboardEmptyPreview() {
    NoorTheme {
        DashboardContent(state = DashboardUiState(), onOpenRamadan = {}, onOpenFeedback = {}, onStartReading = {})
    }
}

@Preview
@Composable
private fun DashboardActivePreview() {
    val log = ActivityLog()
        .recording(ActivityEvent(surah = 1, ayatCount = 7, minutes = 9))
        .recording(ActivityEvent(surah = 112, ayatCount = 4, minutes = 3, isPractice = true))
    NoorTheme(darkTheme = true) {
        DashboardContent(
            state = DashboardUiState(stats = log.stats(), ramadanPlan = RamadanPlan(pagesCompleted = 42)),
            onOpenRamadan = {},
            onOpenFeedback = {},
            onStartReading = {},
            modifier = Modifier.fillMaxWidth().height(900.dp),
        )
    }
}

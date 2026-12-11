package com.noor.quran

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.i18n.R
import com.noor.quran.core.model.ReaderDestination
import com.noor.quran.core.model.ReaderMode
import com.noor.quran.feature.feedback.FeedbackSheet
import com.noor.quran.feature.feedback.FeedbackViewModel
import com.noor.quran.feature.ramadan.RamadanPlannerSheet
import com.noor.quran.feature.ramadan.RamadanViewModel
import com.noor.quran.feature.reader.ReaderSettingsSheet
import com.noor.quran.feature.reader.ReaderViewModel
import androidx.lifecycle.viewmodel.compose.viewModel

/** The four tabs, as on iOS: Home, Verse Flow, Dashboard, Profile. */
internal enum class AppTab(val route: String, val labelRes: Int, val icon: ImageVector) {
    HOME("tab_home", R.string.tabs_home, Icons.Filled.Home),
    FLOW("tab_flow", R.string.tabs_reels, Icons.Filled.ViewCarousel),
    DASHBOARD("tab_dashboard", R.string.tabs_dashboard, Icons.Filled.BarChart),
    PROFILE("tab_profile", R.string.tabs_profile, Icons.Filled.AccountCircle),
}

/** Sheets the root presents over any tab (iOS `.sheet` modifiers on RootView). */
internal class RootSheets {
    var ramadan by mutableStateOf(false)
    var feedbackPage by mutableStateOf<String?>(null)
    var readingText by mutableStateOf(false)
}

@Composable
internal fun MainTabs(container: AppContainer, languageCode: String) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val sheets = remember { RootSheets() }
    var pendingHandled by rememberSaveable { mutableStateOf(false) }
    // Read with AI and Memorise are full-screen practice: the reader's back button replaces the tab bar.
    var readerMode by rememberSaveable { mutableStateOf(ReaderMode.READ) }
    val showTabBar = when {
        route?.startsWith(Routes.FLOW_COVER) == true -> false
        route?.startsWith(Routes.READER) == true -> readerMode == ReaderMode.READ
        else -> true
    }

    val openReader: (ReaderDestination) -> Unit = { nav.openReader(it) }

    LaunchedEffect(Unit) {
        if (!pendingHandled) {
            pendingHandled = true
            PendingRoute.take()?.let(openReader)
        }
    }
    // A tapped Verse of the Day opens its surah in the reader (iOS reminderScheduler.taps).
    LaunchedEffect(container) {
        container.reminderScheduler.taps.collect { ayah -> openReader(ReaderDestination(ayah.surah, ReaderMode.READ)) }
    }

    Scaffold(
        containerColor = NoorThemeTokens.colors.groupedBackground,
        bottomBar = {
            if (showTabBar) TabBar(route, nav)
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            NoorNavHost(nav, container, languageCode, sheets, openReader, onReaderModeChange = { readerMode = it })
        }
    }

    RootSheetsHost(container, languageCode, sheets, openReader)
}

@Composable
private fun TabBar(route: String?, nav: NavHostController) {
    val colors = NoorThemeTokens.colors
    NavigationBar(containerColor = colors.cardBackground, contentColor = colors.text) {
        AppTab.entries.forEach { tab ->
            val selected = route == tab.route || (tab == AppTab.HOME && route?.startsWith(Routes.READER) == true)
            NavigationBarItem(
                selected = selected,
                onClick = { nav.selectTab(tab) },
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { Text(stringResource(tab.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = colors.accent,
                    selectedTextColor = colors.accent,
                    indicatorColor = colors.subtleTint,
                    unselectedIconColor = colors.muted,
                    unselectedTextColor = colors.muted,
                ),
            )
        }
    }
}

@Composable
private fun RootSheetsHost(
    container: AppContainer,
    languageCode: String,
    sheets: RootSheets,
    openReader: (ReaderDestination) -> Unit,
) {
    if (sheets.ramadan) {
        val model: RamadanViewModel = viewModel(key = "root.ramadan") { RamadanViewModel(container.ramadan) }
        RamadanPlannerSheet(
            viewModel = model,
            onOpenReader = openReader,
            onDismiss = { sheets.ramadan = false },
        )
    }
    sheets.feedbackPage?.let { page ->
        // Keyed by page: a fresh form for each place feedback is opened from.
        val model: FeedbackViewModel = viewModel(key = "root.feedback.$page") { FeedbackViewModel(container.feedback, page) }
        FeedbackSheet(viewModel = model, onDismiss = { sheets.feedbackPage = null })
    }
    if (sheets.readingText) {
        // Surah 1 only supplies the translation list and word-by-word languages the sheet offers (as on iOS).
        val model: ReaderViewModel = viewModel(key = "root.readingText.$languageCode") {
            ReaderViewModel(
                surah = 1,
                catalog = container.surahs,
                reader = container.scripture,
                translations = container.translations,
                languageCode = languageCode,
                settings = container.settings,
                wordByWord = container.wordByWord,
            )
        }
        ReaderSettingsSheet(viewModel = model, onDismiss = { sheets.readingText = false })
    }
}

internal object Routes {
    const val READER = "reader"
    const val READER_PATTERN = "reader/{surah}/{mode}"
    const val FLOW_COVER = "flow"
    const val FLOW_COVER_PATTERN = "flow/{surah}"
}

internal fun NavHostController.selectTab(tab: AppTab) {
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** Opens the reader on the Home tab, replacing any reader already open (iOS sets homePath = [destination]). */
internal fun NavHostController.openReader(destination: ReaderDestination) {
    if (destination.surahNumber !in 1..114) return
    navigate("${Routes.READER}/${destination.surahNumber}/${destination.mode.rawValue}") {
        popUpTo(AppTab.HOME.route) { inclusive = false }
        launchSingleTop = true
    }
}

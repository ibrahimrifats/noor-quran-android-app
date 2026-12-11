package com.noor.quran

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.noor.quran.core.model.ReaderDestination
import com.noor.quran.core.model.ReaderMode
import com.noor.quran.feature.dashboard.DashboardScreen
import com.noor.quran.feature.dashboard.DashboardViewModel
import com.noor.quran.feature.home.HomeScreen
import com.noor.quran.feature.home.HomeViewModel
import com.noor.quran.feature.profile.ProfileScreen
import com.noor.quran.feature.profile.ProfileViewModel
import com.noor.quran.feature.reader.ReaderScreen
import com.noor.quran.feature.reader.ReaderViewModel
import com.noor.quran.feature.reader.VerseFlowScreen

/** Every screen and how features ask for each other (iOS RootView's tabs and navigationDestination). */
@Composable
internal fun NoorNavHost(
    nav: NavHostController,
    container: AppContainer,
    languageCode: String,
    sheets: RootSheets,
    openReader: (ReaderDestination) -> Unit,
    onReaderModeChange: (ReaderMode) -> Unit,
) {
    val openFlowCover: (Int) -> Unit = { surah -> nav.navigate("${Routes.FLOW_COVER}/${surah.coerceIn(1, 114)}") }

    NavHost(navController = nav, startDestination = AppTab.HOME.route) {
        composable(AppTab.HOME.route) {
            val model: HomeViewModel = viewModel { HomeViewModel(container.surahs) }
            HomeScreen(
                viewModel = model,
                onOpenRamadan = { sheets.ramadan = true },
                onOpenFlow = openFlowCover,
                onOpenReader = openReader,
            )
        }

        // Same name and icon as the Verse Flow button on Home and in the reader.
        composable(AppTab.FLOW.route) {
            VerseFlowScreen(
                initialSurah = 1,
                embeddedInTab = true,
                catalog = container.surahs,
                scripture = container.scripture,
                translations = container.translations,
                settings = container.settings,
                wordByWord = container.wordByWord,
                tafseer = container.tafseer,
                bookmarks = container.bookmarks,
                likes = container.likes,
                languageCode = languageCode,
                onOpenListReader = { surah -> openReader(ReaderDestination(surah, ReaderMode.READ)) },
                onClose = {},
                audio = container.audio,
            )
        }

        composable(AppTab.DASHBOARD.route) {
            val model: DashboardViewModel = viewModel { DashboardViewModel(container.activity, container.ramadan) }
            DashboardScreen(
                viewModel = model,
                onOpenRamadan = { sheets.ramadan = true },
                onOpenFeedback = { sheets.feedbackPage = "dashboard" },
                onStartReading = { openReader(ReaderDestination(1, ReaderMode.READ)) },
            )
        }

        composable(AppTab.PROFILE.route) {
            val model: ProfileViewModel = viewModel { ProfileViewModel(container.auth, container.settings) }
            ProfileScreen(
                viewModel = model,
                modelStorage = container.recitationModel,
                onOpenFeedback = { sheets.feedbackPage = "profile" },
                onOpenReadingText = { sheets.readingText = true },
            )
        }

        composable(
            route = Routes.READER_PATTERN,
            arguments = listOf(
                navArgument("surah") { type = NavType.IntType },
                navArgument("mode") { type = NavType.StringType },
            ),
        ) { entry ->
            val surah = (entry.arguments?.getInt("surah") ?: 1).coerceIn(1, 114)
            val mode = ReaderMode.fromRaw(entry.arguments?.getString("mode"))
            val model: ReaderViewModel = viewModel(key = "reader.$surah.$languageCode") {
                ReaderViewModel(
                    surah = surah,
                    catalog = container.surahs,
                    reader = container.scripture,
                    translations = container.translations,
                    languageCode = languageCode,
                    settings = container.settings,
                    wordByWord = container.wordByWord,
                )
            }
            ReaderScreen(
                viewModel = model,
                onBack = { nav.popBackStack() },
                initialMode = mode,
                pronunciation = container.pronunciation,
                activity = container.activity,
                tafseer = container.tafseer,
                audio = container.audio,
                bookmarks = container.bookmarks,
                onNavigateSurah = { next -> openReader(ReaderDestination(next, mode)) },
                onOpenFlow = openFlowCover,
                onModeChange = onReaderModeChange,
            )
        }

        // Full-screen Verse Flow opened from Home or the reader (iOS fullScreenCover).
        composable(
            route = Routes.FLOW_COVER_PATTERN,
            arguments = listOf(navArgument("surah") { type = NavType.IntType }),
        ) { entry ->
            val surah = (entry.arguments?.getInt("surah") ?: 1).coerceIn(1, 114)
            VerseFlowScreen(
                initialSurah = surah,
                embeddedInTab = false,
                catalog = container.surahs,
                scripture = container.scripture,
                translations = container.translations,
                settings = container.settings,
                wordByWord = container.wordByWord,
                tafseer = container.tafseer,
                bookmarks = container.bookmarks,
                likes = container.likes,
                languageCode = languageCode,
                onOpenListReader = { target ->
                    nav.popBackStack()
                    openReader(ReaderDestination(target, ReaderMode.READ))
                },
                onClose = { nav.popBackStack() },
                audio = container.audio,
            )
        }
    }
}

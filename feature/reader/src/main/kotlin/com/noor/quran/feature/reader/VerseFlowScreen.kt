package com.noor.quran.feature.reader

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.noor.quran.core.audio.RecitationAudio
import com.noor.quran.core.data.ports.BookmarkStore
import com.noor.quran.core.data.ports.LikeStore
import com.noor.quran.core.data.ports.ScriptureReader
import com.noor.quran.core.data.ports.SurahCatalog
import com.noor.quran.core.data.ports.TafseerReader
import com.noor.quran.core.data.ports.TranslationCatalog
import com.noor.quran.core.data.ports.WordByWordReader
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.i18n.R
import com.noor.quran.core.model.AyahRef
import com.noor.quran.core.model.Bookmark
import com.noor.quran.core.settings.SettingsStore

/**
 * Verse Flow (iOS `VerseFlowView`): swipe vertically through one ayah per
 * page, jump to any surah or a random ayah, like, bookmark, share, play, and
 * open tafseer, settings or the list reader from the 3-dot menu.
 *
 * As a tab ([embeddedInTab]) there is nothing to close and the tab bar owns
 * the bottom edge; as a full-screen cover it shows a back button.
 */
@Composable
public fun VerseFlowScreen(
    initialSurah: Int,
    embeddedInTab: Boolean,
    catalog: SurahCatalog,
    scripture: ScriptureReader,
    translations: TranslationCatalog,
    settings: SettingsStore,
    wordByWord: WordByWordReader?,
    tafseer: TafseerReader?,
    bookmarks: BookmarkStore,
    likes: LikeStore,
    languageCode: String,
    onOpenListReader: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    audio: RecitationAudio? = null,
) {
    val viewModel: VerseFlowViewModel = viewModel(key = "verse-flow-$languageCode") {
        VerseFlowViewModel(
            initialSurah = initialSurah,
            catalog = catalog,
            scripture = scripture,
            translations = translations,
            settingsStore = settings,
            wordByWord = wordByWord,
            bookmarks = bookmarks,
            likes = likes,
            languageCode = languageCode,
            audio = audio,
            savedState = createSavedStateHandle(),
        )
    }
    LaunchedEffect(initialSurah) { viewModel.openInitial(initialSurah) }
    DisposableEffect(viewModel) { onDispose { viewModel.stopAudio() } }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val content by viewModel.content.collectAsStateWithLifecycle()
    var showSurahPicker by rememberSaveable { mutableStateOf(false) }
    var showTranslationPicker by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var tafseerAyah by rememberSaveable { mutableStateOf<Int?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val limitMessage = stringResource(R.string.saved_count, Bookmark.MAX_COUNT)
    LaunchedEffect(state.bookmarkLimitReached) {
        if (state.bookmarkLimitReached) {
            viewModel.consumeBookmarkLimit()
            snackbar.showSnackbar(limitMessage)
        }
    }

    Box(modifier.fillMaxSize()) {
        AmbientBackground()
        when (val reader = state.reader.content) {
            ReaderContent.Loading -> CircularProgressIndicator(
                color = NoorThemeTokens.colors.accent,
                modifier = Modifier.align(Alignment.Center),
            )
            ReaderContent.Unavailable -> ReaderOffline(onRetry = viewModel::retry)
            is ReaderContent.Ready -> {
                FlowPager(
                    state = state,
                    ready = reader,
                    viewModel = viewModel,
                    embeddedInTab = embeddedInTab,
                    hasTafseer = tafseer != null,
                    onTafseer = { tafseerAyah = it },
                    onSettings = { showSettings = true },
                    onListReader = {
                        if (!embeddedInTab) onClose()
                        onOpenListReader(reader.surah.number)
                    },
                )
                LeadingScrubber(current = state.activeAyah, total = reader.text.ayat.size, modifier = Modifier.align(Alignment.CenterStart))
                FlowTopBar(
                    surahName = reader.surah.nameTransliterated,
                    activeAyah = state.activeAyah,
                    languageLabel = (state.reader.currentTranslation?.languageCode ?: languageCode).uppercase(),
                    embeddedInTab = embeddedInTab,
                    onBack = onClose,
                    onRandom = viewModel::jumpToRandomAyah,
                    onTranslation = { showTranslationPicker = true },
                    onSurah = { showSurahPicker = true },
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }

    if (showSurahPicker) {
        SurahPickerSheet(
            surahs = state.filteredSurahs,
            query = state.surahQuery,
            onQueryChange = viewModel::setSurahQuery,
            onPick = { surah ->
                showSurahPicker = false
                viewModel.switchSurah(surah.number, 1)
            },
            onDismiss = { showSurahPicker = false },
        )
    }
    if (showTranslationPicker) {
        TranslationPicker(translations, settings, languageCode, onDismiss = { showTranslationPicker = false })
    }
    if (showSettings) {
        ReaderSettingsSheet(model = content, onDismiss = { showSettings = false })
    }
    val ready = state.reader.content as? ReaderContent.Ready
    val tafseerTarget = tafseerAyah
    if (tafseerTarget != null && tafseer != null && ready != null) {
        TafseerSheet(ready.surah, tafseerTarget, languageCode, tafseer, onDismiss = { tafseerAyah = null })
    }
}

@Composable
private fun FlowPager(
    state: VerseFlowUiState,
    ready: ReaderContent.Ready,
    viewModel: VerseFlowViewModel,
    embeddedInTab: Boolean,
    hasTafseer: Boolean,
    onTafseer: (Int) -> Unit,
    onSettings: () -> Unit,
    onListReader: () -> Unit,
) {
    val rows = state.reader.ayat
    if (rows.isEmpty()) return
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    // A new pager per jump, so a jump lands on its ayah even within the same surah.
    key(state.surahNumber, state.jumpId) {
        val pagerState = rememberPagerState(
            initialPage = rows.indexOfFirst { it.number == state.activeAyah }.coerceAtLeast(0),
        ) { rows.size }
        LaunchedEffect(pagerState, rows) {
            snapshotFlow { pagerState.settledPage }.collect { page ->
                rows.getOrNull(page)?.let { viewModel.onActiveAyah(it.number) }
            }
        }
        VerticalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            // Reels feel: a short drag (15% of the page) or any flick moves exactly one ayah;
            // the default needs half a page, which felt like a long scroll.
            flingBehavior = PagerDefaults.flingBehavior(
                state = pagerState,
                pagerSnapDistance = PagerSnapDistance.atMost(1),
                snapPositionalThreshold = 0.15f,
            ),
            key = { page -> rows[page].number },
            modifier = Modifier.fillMaxSize().then(if (embeddedInTab) Modifier.navigationBarsPadding() else Modifier),
        ) { page ->
            val row = rows[page]
            val ref = runCatching { AyahRef(ready.surah.number, row.number) }.getOrNull()
            val isLiked = ref != null && ref in state.liked
            val isSaved = ref != null && ref in state.bookmarked
            VersePage(
                surah = ready.surah,
                row = row,
                settings = state.reader.settings,
                script = state.reader.script,
                actions = VersePageActions(
                    isLiked = isLiked,
                    isSaved = isSaved,
                    audioButton = if (viewModel.hasAudio) state.audioStatus.buttonFor(ready.surah.number, row.number) else null,
                    hasTafseer = hasTafseer,
                    hasListReader = true,
                    onLike = {
                        haptics.performHapticFeedback(if (isLiked) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                        viewModel.toggleLike(row.number)
                    },
                    onBookmark = {
                        haptics.performHapticFeedback(if (isSaved) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                        viewModel.toggleBookmark(row.number)
                    },
                    onShare = { viewModel.shareText(row.number)?.let { shareAyah(context, it) } },
                    onPlay = { viewModel.togglePlay(row.number) },
                    onTafseer = { onTafseer(row.number) },
                    onSettings = onSettings,
                    onListReader = onListReader,
                ),
            )
        }
    }
}

/** The Android share sheet with the same plain text iOS shares. */
private fun shareAyah(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    runCatching { context.startActivity(Intent.createChooser(send, null)) }
}

/** The grouped background with a soft radial glow from the top (iOS `ambientBackground`). */
@Composable
private fun AmbientBackground() {
    val colors = NoorThemeTokens.colors
    val radius = with(LocalDensity.current) { 460.dp.toPx() }
    val heroTint = colors.heroTint.copy(alpha = 0.85f)
    val pastel = colors.pastelA.copy(alpha = 0.14f)
    Box(
        Modifier
            .fillMaxSize()
            .background(colors.groupedBackground)
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        0.04f to heroTint,
                        0.5f to pastel,
                        1f to Color.Transparent,
                        center = Offset(size.width / 2, 0f),
                        radius = radius,
                    ),
                )
            },
    )
}

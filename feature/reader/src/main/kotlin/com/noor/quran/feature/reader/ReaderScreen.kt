package com.noor.quran.feature.reader

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.noor.quran.core.audio.RecitationAudio
import com.noor.quran.core.data.ports.ActivityStore
import com.noor.quran.core.data.ports.BookmarkStore
import com.noor.quran.core.data.ports.TafseerReader
import com.noor.quran.core.design.NoorThemeTokens
import com.noor.quran.core.i18n.R
import com.noor.quran.core.model.ReaderMode
import com.noor.quran.core.recitation.MockPronunciationEngine
import com.noor.quran.core.recitation.PronunciationEngine

/**
 * The Quran reading screen with Read, Read with AI and Memorize (iOS
 * `ReaderView`). The surah lives in [viewModel]; mode, peeks, focus, the take
 * and ayah audio live in a screen-scoped [ReaderSessionViewModel].
 *
 * [bookmarks] is accepted for the app's wiring; the iOS reader has no
 * bookmark control yet, so this screen shows none either.
 */
@Suppress("UNUSED_PARAMETER")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun ReaderScreen(
    viewModel: ReaderViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialMode: ReaderMode = ReaderMode.READ,
    pronunciation: PronunciationEngine = remember { MockPronunciationEngine() },
    activity: ActivityStore? = null,
    tafseer: TafseerReader? = null,
    audio: RecitationAudio? = null,
    bookmarks: BookmarkStore? = null,
    onNavigateSurah: ((Int) -> Unit)? = null,
    onOpenFlow: ((Int) -> Unit)? = null,
    onModeChange: (ReaderMode) -> Unit = {},
) {
    val session: ReaderSessionViewModel = viewModel(key = "reader-session-${viewModel.surahNumber}") {
        ReaderSessionViewModel(viewModel, initialMode, pronunciation, activity, audio)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sessionState by session.uiState.collectAsStateWithLifecycle()
    // The app shell hides its tab bar in the practice modes, which have their own back button.
    LaunchedEffect(sessionState.mode) { onModeChange(sessionState.mode) }
    val audioStatus by session.audioStatus.collectAsStateWithLifecycle()
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showChecks by rememberSaveable { mutableStateOf(false) }
    var tafseerAyah by rememberSaveable { mutableStateOf<Int?>(null) }

    LaunchedEffect(viewModel) { viewModel.ensureLoaded() }
    // Leaving the reader mid-take stops the microphone at once, not at the end-of-silence timer.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { session.resetPractice() }
    DisposableEffect(session) { onDispose { session.onLeave() } }

    val startTake = rememberMicStarter(session)
    val context = LocalContext.current
    val colors = NoorThemeTokens.colors
    val ready = state.content as? ReaderContent.Ready
    val showDock = ready != null && sessionState.mode != ReaderMode.READ

    Scaffold(
        modifier = modifier,
        containerColor = colors.groupedBackground,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    if (ready != null) {
                        Text(
                            ready.surah.nameTransliterated,
                            style = ReaderType.body.copy(fontWeight = ReaderType.subheadlineSemibold.fontWeight),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.reader_back), tint = colors.accent)
                    }
                },
                actions = {
                    if (onOpenFlow != null) {
                        IconButton(onClick = { onOpenFlow(viewModel.surahNumber) }) {
                            Icon(Icons.Filled.ViewCarousel, contentDescription = stringResource(R.string.reader_views_flow), tint = colors.accent)
                        }
                    }
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.reader_settings), tint = colors.accent)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = colors.groupedBackground,
                    scrolledContainerColor = colors.groupedBackground,
                    titleContentColor = colors.text,
                ),
            )
        },
        bottomBar = {
            if (showDock) {
                MicDock(
                    mode = sessionState.mode,
                    practice = sessionState.practice,
                    allRevealed = sessionState.allRevealed,
                    showUnvalidatedChecks = state.settings.showTajweedChecks,
                    hasNextAyah = sessionState.nextAyah != null,
                    actions = MicDockActions(
                        onStart = startTake,
                        onStop = session::stopPractice,
                        onReset = session::resetPractice,
                        onToggleRevealAll = session::toggleRevealAll,
                        onSeeDetails = { showChecks = true },
                        onNextAyah = session::goToNextAyah,
                        onOpenSettings = { openAppSettings(context) },
                    ),
                    modifier = Modifier.navigationBarsPadding(),
                )
            }
        },
    ) { padding ->
        when (val content = state.content) {
            ReaderContent.Loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = colors.accent)
            }
            ReaderContent.Unavailable -> ReaderOffline(onRetry = viewModel::retry, modifier = Modifier.padding(padding))
            is ReaderContent.Ready -> ReaderList(
                content = content,
                state = state,
                session = sessionState,
                audioStatus = audioStatus,
                hasAudio = session.audio != null,
                hasTafseer = tafseer != null,
                padding = padding,
                actions = ReaderListActions(
                    onModeChange = session::setMode,
                    onShowTranslation = { show -> viewModel.updateSettings { it.copy(showTranslation = show) } },
                    onTogglePeek = session::togglePeek,
                    onFocus = session::focus,
                    onOpenTafseer = { tafseerAyah = it },
                    onTogglePlay = session::togglePlay,
                    onNavigateSurah = onNavigateSurah,
                ),
            )
        }
    }

    if (showSettings) {
        ReaderSettingsSheet(model = viewModel.content, onDismiss = { showSettings = false })
    }
    val tafseerTarget = tafseerAyah
    if (tafseerTarget != null && tafseer != null && ready != null) {
        TafseerSheet(
            surah = ready.surah,
            ayahNumber = tafseerTarget,
            languageCode = viewModel.languageCode,
            reader = tafseer,
            onDismiss = { tafseerAyah = null },
        )
    }
    if (showChecks && ready != null) {
        TajweedChecksSheet(
            checks = sessionState.practice.checks,
            tokens = sessionState.practice.checkTokens,
            arabicWords = sessionState.checkedWords,
            script = state.script,
            onDismiss = { showChecks = false },
        )
    }
}

/**
 * Asks for the microphone only when the reader starts a take (INVARIANTS #4);
 * a refusal shows the dock's "Microphone is blocked" state.
 */
@Composable
private fun rememberMicStarter(session: ReaderSessionViewModel): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        session.startPractice(permissionGranted = granted)
    }
    return remember(context, launcher, session) {
        {
            val granted = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (granted) session.startPractice(permissionGranted = true) else launcher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
}

private fun openAppSettings(context: android.content.Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

internal class ReaderListActions(
    val onModeChange: (ReaderMode) -> Unit,
    val onShowTranslation: (Boolean) -> Unit,
    val onTogglePeek: (Int) -> Unit,
    val onFocus: (Int) -> Unit,
    val onOpenTafseer: (Int) -> Unit,
    val onTogglePlay: (Int) -> Unit,
    val onNavigateSurah: ((Int) -> Unit)?,
)

@Composable
private fun ReaderList(
    content: ReaderContent.Ready,
    state: ReaderUiState,
    session: ReaderSessionUiState,
    audioStatus: AyahAudioStatus,
    hasAudio: Boolean,
    hasTafseer: Boolean,
    padding: PaddingValues,
    actions: ReaderListActions,
) {
    val surah = content.surah
    val memorize = session.mode == ReaderMode.MEMORIZE
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 16.dp),
    ) {
        item(key = "pickers", contentType = "pickers") {
            ReaderHeader(
                surah = surah,
                mode = session.mode,
                showTranslation = state.settings.showTranslation,
                script = state.script,
                onModeChange = actions.onModeChange,
                onShowTranslation = actions.onShowTranslation,
            )
        }
        itemsIndexed(state.ayat, key = { _, row -> row.number }, contentType = { _, _ -> "ayah" }) { index, row ->
            val n = row.number
            SectionCard(isFirst = index == 0, isLast = index == state.ayat.lastIndex) {
                AyahRow(
                    surahNumber = surah.number,
                    row = row,
                    arabicWords = if (n == session.markedAyah) session.markedAyahWords else row.words,
                    settings = state.settings,
                    script = state.script,
                    isMasked = session.isMasked(n),
                    isFocused = session.isFocused(n),
                    markedWords = if (n == session.markedAyah) session.markedWords else emptySet(),
                    audioButton = if (hasAudio) audioStatus.buttonFor(surah.number, n) else null,
                    onTogglePeek = if (memorize) ({ actions.onTogglePeek(n) }) else null,
                    onOpenTafseer = if (hasTafseer) ({ actions.onOpenTafseer(n) }) else null,
                    onFocus = if (session.checksMode) ({ actions.onFocus(n) }) else null,
                    onTogglePlay = if (hasAudio) ({ actions.onTogglePlay(n) }) else null,
                )
            }
        }
        item(key = "footer", contentType = "footer") {
            ReaderFooter(
                surah = surah,
                credit = content.credit,
                translation = state.currentTranslation,
                onNavigateSurah = actions.onNavigateSurah,
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
            )
        }
    }
}

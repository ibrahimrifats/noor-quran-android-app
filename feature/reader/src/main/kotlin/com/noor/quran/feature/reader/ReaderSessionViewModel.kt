package com.noor.quran.feature.reader

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noor.quran.core.audio.PlaybackState
import com.noor.quran.core.audio.RecitationAudio
import com.noor.quran.core.data.ports.ActivityStore
import com.noor.quran.core.model.AyahRef
import com.noor.quran.core.model.ReaderMode
import com.noor.quran.core.recitation.PronunciationEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** What the reader screen keeps besides the surah itself (iOS `ReaderView`'s `@State`). */
internal data class ReaderSession(
    val mode: ReaderMode,
    val revealedAyat: Set<Int> = emptySet(),
    val focusAyah: Int? = null,
)

/** Everything the screen derives from the content, the session and the take, worked out once per change. */
@Immutable
internal data class ReaderSessionUiState(
    val mode: ReaderMode,
    val revealedAyat: Set<Int> = emptySet(),
    val practice: PracticeState = PracticeState(),
    /** Read with AI with the tajweed-checks opt-in: one focused ayah per take. */
    val checksMode: Boolean = false,
    val activeFocus: Int? = null,
    val nextAyah: Int? = null,
    val allRevealed: Boolean = false,
    val dockAyat: List<Int> = emptyList(),
    /** The ayah whose words carry check marks, its words and the marked word indexes. */
    val markedAyah: Int? = null,
    val markedAyahWords: List<String> = emptyList(),
    val markedWords: Set<Int> = emptySet(),
    /** Words of the checked ayah for the checks sheet. */
    val checkedWords: List<String> = emptyList(),
) {
    fun isMasked(ayah: Int): Boolean = mode == ReaderMode.MEMORIZE && ayah !in revealedAyat

    fun isFocused(ayah: Int): Boolean = checksMode && ayah == activeFocus
}

/** Pure derivation of [ReaderSessionUiState], kept apart so it can be tested without a screen. */
internal fun deriveSession(
    reader: ReaderUiState,
    session: ReaderSession,
    practice: PracticeState,
    wordsFor: (Int) -> List<String>,
): ReaderSessionUiState {
    val numbers = reader.ayat.map { it.number }
    val checksMode = session.mode == ReaderMode.AI && reader.settings.showTajweedChecks
    val focus = session.focusAyah?.takeIf { it in numbers } ?: numbers.firstOrNull()
    val activeFocus = if (checksMode) focus else null
    val nextAyah = activeFocus?.let { current ->
        val index = numbers.indexOf(current)
        numbers.getOrNull(index + 1)
    }
    val checked = practice.checkedAyah
    val checkedWords = if (checked != null) wordsFor(checked) else emptyList()
    val markedAyah = checked?.takeIf { checksMode && practice.checks.isNotEmpty() }
    val markedWords = if (markedAyah != null &&
        checkedWords.isNotEmpty() &&
        practice.checks.all { it.wordIndex in checkedWords.indices }
    ) {
        practice.checks.map { it.wordIndex }.toSet()
    } else {
        emptySet()
    }
    return ReaderSessionUiState(
        mode = session.mode,
        revealedAyat = session.revealedAyat,
        practice = practice,
        checksMode = checksMode,
        activeFocus = activeFocus,
        nextAyah = nextAyah,
        allRevealed = numbers.isNotEmpty() && session.revealedAyat.size >= numbers.size,
        dockAyat = if (checksMode) listOfNotNull(activeFocus).ifEmpty { numbers } else numbers,
        markedAyah = markedAyah,
        markedAyahWords = if (markedAyah != null) checkedWords else emptyList(),
        markedWords = markedWords,
        checkedWords = checkedWords,
    )
}

/**
 * The reader screen's own state: mode, Memorize peeks, the focused ayah, the
 * take ([PracticeController]) and ayah audio. The surah itself stays in
 * [ReaderViewModel], as on iOS.
 */
internal class ReaderSessionViewModel(
    private val reader: ReaderViewModel,
    initialMode: ReaderMode,
    engine: PronunciationEngine,
    activity: ActivityStore?,
    audio: RecitationAudio?,
) : ViewModel() {
    val practice = PracticeController(engine, activity, viewModelScope)
    private val session = MutableStateFlow(ReaderSession(mode = initialMode))

    val audio: AyahAudioController? = audio?.let {
        AyahAudioController(it, viewModelScope, next = ::nextToPlay)
    }

    val uiState: StateFlow<ReaderSessionUiState> =
        combine(reader.uiState, session, practice.state) { r, s, p ->
            deriveSession(r, s, p, reader::arabicWords)
        }.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            deriveSession(reader.uiState.value, session.value, practice.state.value, reader::arabicWords),
        )

    /** Which ayah's play button shows what; drops the playback position so rows don't redraw on each tick. */
    val audioStatus: StateFlow<AyahAudioStatus> = (this.audio?.state ?: MutableStateFlow(PlaybackState.Idle))
        .map { it.toStatus() }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, AyahAudioStatus())

    init {
        // Turning the checks on or off starts a new take, as on iOS.
        reader.uiState.map { it.settings.showTajweedChecks }
            .distinctUntilChanged()
            .drop(1)
            .onEach { practice.reset() }
            .launchIn(viewModelScope)
    }

    fun setMode(mode: ReaderMode) {
        if (session.value.mode == mode) return
        // Each mode starts its own take; never carry one across modes.
        practice.reset()
        session.update {
            it.copy(mode = mode, revealedAyat = if (mode == ReaderMode.MEMORIZE) emptySet() else it.revealedAyat)
        }
    }

    fun togglePeek(ayah: Int) {
        session.update {
            val revealed = if (ayah in it.revealedAyat) it.revealedAyat - ayah else it.revealedAyat + ayah
            it.copy(revealedAyat = revealed)
        }
    }

    fun toggleRevealAll() {
        val all = reader.uiState.value.ayat.map { it.number }
        session.update { it.copy(revealedAyat = if (uiState.value.allRevealed) emptySet() else all.toSet()) }
    }

    fun focus(ayah: Int) {
        session.update { it.copy(focusAyah = ayah) }
        practice.reset()
    }

    fun goToNextAyah() {
        val next = uiState.value.nextAyah ?: return
        focus(next)
    }

    fun startPractice(permissionGranted: Boolean) {
        val state = uiState.value
        practice.start(
            surah = reader.surahNumber,
            ayahNumbers = state.dockAyat,
            showUnvalidatedChecks = state.checksMode,
            permissionGranted = permissionGranted,
        )
    }

    fun stopPractice() = practice.stop()

    fun resetPractice() = practice.reset()

    fun togglePlay(ayah: Int) {
        val ref = runCatching { AyahRef(reader.surahNumber, ayah) }.getOrNull() ?: return
        audio?.toggle(ref)
    }

    /** Leaving the screen stops the microphone and the recitation at once. */
    fun onLeave() {
        practice.reset()
        audio?.stop()
    }

    private fun nextToPlay(finished: AyahRef): AyahRef? {
        if (session.value.mode != ReaderMode.READ) return null
        val numbers = reader.uiState.value.ayat.map { it.number }
        val next = numbers.getOrNull(numbers.indexOf(finished.ayah) + 1) ?: return null
        return runCatching { AyahRef(finished.surah, next) }.getOrNull()
    }

    override fun onCleared() {
        onLeave()
    }
}

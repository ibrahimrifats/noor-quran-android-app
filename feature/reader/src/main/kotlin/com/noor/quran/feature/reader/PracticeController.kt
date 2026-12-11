package com.noor.quran.feature.reader

import androidx.compose.runtime.Immutable
import com.noor.quran.core.data.ports.ActivityStore
import com.noor.quran.core.model.ActivityEvent
import com.noor.quran.core.model.AyahRef
import com.noor.quran.core.recitation.FailureReason
import com.noor.quran.core.recitation.PronunciationEngine
import com.noor.quran.core.recitation.RecitationCheck
import com.noor.quran.core.recitation.RecitationEvent
import com.noor.quran.core.recitation.RecitationOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Where a take is (iOS `PracticePhase`). */
public sealed interface PracticePhase {
    public data object Idle : PracticePhase

    /** The model is getting ready: [progress] is the real download fraction, or null while opening it from disk. */
    public data class Preparing(val progress: Float?) : PracticePhase

    public data object Listening : PracticePhase

    public data object Checking : PracticePhase

    public data object Ended : PracticePhase

    public data object PermissionDenied : PracticePhase

    public data class Failed(val reason: FailureReason) : PracticePhase
}

@Immutable
public data class PracticeState(
    val phase: PracticePhase = PracticePhase.Idle,
    val heardText: String = "",
    val checks: List<RecitationCheck> = emptyList(),
    val checkTokens: List<String> = emptyList(),
    /** The ayah a single-ayah take checked; null for a multi-ayah take. */
    val checkedAyah: Int? = null,
    val didReceiveChecks: Boolean = false,
)

/**
 * Drives [PronunciationEngine] for Read with AI and Memorize (iOS
 * `PracticeController`). The screen asks for the microphone only when the
 * reader starts a take (INVARIANTS #4) and passes the answer in; audio never
 * leaves the device. Every judgement shown comes from the engine's events.
 */
public class PracticeController(
    private val engine: PronunciationEngine,
    private val activity: ActivityStore?,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow(PracticeState())
    public val state: StateFlow<PracticeState> = _state.asStateFlow()

    private var takeJob: Job? = null

    public fun start(
        surah: Int,
        ayahNumbers: List<Int>,
        showUnvalidatedChecks: Boolean = false,
        permissionGranted: Boolean = true,
    ) {
        if (!permissionGranted) {
            _state.update { it.copy(phase = PracticePhase.PermissionDenied) }
            return
        }
        takeJob?.cancel()
        takeJob = scope.launch { runTake(surah, ayahNumbers, showUnvalidatedChecks) }
    }

    private suspend fun runTake(surah: Int, ayahNumbers: List<Int>, showUnvalidatedChecks: Boolean) {
        if (!engine.isReady()) {
            _state.update { it.copy(phase = PracticePhase.Preparing(null)) }
            try {
                engine.prepare { progress -> showDownload(progress) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.update { it.copy(phase = PracticePhase.Failed(FailureReason.MODEL_UNAVAILABLE)) }
                return
            }
        }

        _state.update {
            it.copy(
                heardText = "",
                checks = emptyList(),
                checkTokens = emptyList(),
                didReceiveChecks = false,
                checkedAyah = ayahNumbers.singleOrNull(),
            )
        }
        val refs = ayahNumbers.mapNotNull { runCatching { AyahRef(surah, it) }.getOrNull() }
        try {
            engine.start(refs, RecitationOptions(showsUnvalidatedChecks = showUnvalidatedChecks)).collect { event ->
                handle(event, surah, ayahNumbers.size)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            _state.update { it.copy(phase = PracticePhase.Failed(FailureReason.UNKNOWN)) }
        }
    }

    private suspend fun handle(event: RecitationEvent, surah: Int, ayatCount: Int) {
        when (event) {
            RecitationEvent.Listening -> _state.update { it.copy(phase = PracticePhase.Listening) }
            is RecitationEvent.Heard -> _state.update { it.copy(heardText = event.text) }
            RecitationEvent.Checking -> _state.update { it.copy(phase = PracticePhase.Checking) }
            is RecitationEvent.Checks -> _state.update {
                it.copy(checks = event.checks, checkTokens = event.tokens, didReceiveChecks = true)
            }
            RecitationEvent.Ended -> {
                _state.update { it.copy(phase = PracticePhase.Ended) }
                val store = activity ?: return
                try {
                    store.record(ActivityEvent(surah = surah, ayatCount = ayatCount, minutes = 1, isPractice = true))
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // A lost activity entry must not break the take.
                }
            }
            is RecitationEvent.Failed -> _state.update { it.copy(phase = PracticePhase.Failed(event.reason)) }
        }
    }

    /**
     * Moves the download bar forward only: progress may arrive from another
     * thread and out of order, and a bar that jumps back reads as broken.
     */
    internal fun showDownload(progress: Float) {
        val clamped = progress.coerceIn(0f, 1f)
        _state.update { current ->
            val phase = current.phase as? PracticePhase.Preparing ?: return@update current
            val shown = phase.progress
            if (shown != null && clamped <= shown) current else current.copy(phase = PracticePhase.Preparing(clamped))
        }
    }

    public fun stop() {
        engine.stop()
    }

    public fun reset() {
        takeJob?.cancel()
        takeJob = null
        engine.cancel()
        _state.value = PracticeState()
    }
}

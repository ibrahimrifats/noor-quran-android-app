package com.noor.quran.core.recitation

import com.noor.quran.core.model.AyahRef
import kotlinx.coroutines.flow.Flow

/**
 * On-device recitation practice, the same contract as the web's
 * PronunciationEngine (apps/web/src/types/pronunciation.ts).
 *
 * The real adapter wraps the Quran Lab TajweedFormer SDK and is added by its
 * own task, following .agents/skills/quranlab-sdk/SKILL.md: any mistake,
 * highlight or score shown must come from that skill's documented engine,
 * never from comparing decoded text with the ayah. Audio never leaves the
 * device (INVARIANTS: privacy).
 */
public interface PronunciationEngine {
    /** Downloads (resumable) and opens the model. [onProgress] gets 0.0..1.0. */
    public suspend fun prepare(onProgress: (Float) -> Unit = {})

    /** True when [prepare] would return at once. */
    public fun isReady(): Boolean

    /** Listens while the reader recites [ayat]; ends after [stop] or [cancel]. */
    public fun start(ayat: List<AyahRef>, options: RecitationOptions = RecitationOptions()): Flow<RecitationEvent>

    /** Ends the take gracefully: what is still being processed is reported first. */
    public fun stop()

    /** Ends the take and drops anything not yet reported. */
    public fun cancel()
}

/** What a take reports. Judgements are added with the SDK adapter, from its engine only. */
public sealed interface RecitationEvent {
    public data object Listening : RecitationEvent

    /** Text the model heard so far: shown as "heard", never as a verdict. */
    public data class Heard(val text: String, val settled: Boolean) : RecitationEvent

    /** The take ended and the engine is still working out its checks. */
    public data object Checking : RecitationEvent

    /** The engine's checks for the take, with the unit tokens it heard (from ref/engine.md only). */
    public data class Checks(val checks: List<RecitationCheck>, val tokens: List<String>) : RecitationEvent

    public data object Ended : RecitationEvent

    public data class Failed(val reason: FailureReason) : RecitationEvent
}

public enum class FailureReason { MICROPHONE_DENIED, MODEL_UNAVAILABLE, DEVICE_UNSUPPORTED, UNKNOWN }

public data class RecitationOptions(
    /** Show checks whose calibration status is `unverified` or `experimental` (Profile opt-in, default off). */
    val showsUnvalidatedChecks: Boolean = false,
)

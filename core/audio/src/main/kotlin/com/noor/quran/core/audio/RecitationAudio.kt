package com.noor.quran.core.audio

import com.noor.quran.core.model.AyahRef
import kotlinx.coroutines.flow.StateFlow

/**
 * Ayah recitation playback. Screens use this port; the Media3 adapter
 * (docs/tasks) implements it with [SourceFailover] underneath.
 */
public interface RecitationAudio {
    public val state: StateFlow<PlaybackState>

    public fun play(ayah: AyahRef)

    public fun pause()

    public fun stop()
}

public sealed interface PlaybackState {
    public data object Idle : PlaybackState

    public data class Loading(val ayah: AyahRef, val sourceIndex: Int) : PlaybackState

    public data class Playing(val ayah: AyahRef, val positionMs: Long) : PlaybackState

    public data class Paused(val ayah: AyahRef) : PlaybackState

    /** Every source failed: offline, or EveryAyah and our backup are both down. */
    public data class Failed(val ayah: AyahRef) : PlaybackState
}

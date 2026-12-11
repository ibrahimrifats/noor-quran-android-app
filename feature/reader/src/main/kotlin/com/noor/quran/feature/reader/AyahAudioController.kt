package com.noor.quran.feature.reader

import com.noor.quran.core.audio.PlaybackState
import com.noor.quran.core.audio.RecitationAudio
import com.noor.quran.core.model.AyahRef
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Per-ayah play / pause on top of [RecitationAudio] (Android task 010; iOS
 * has no player yet). When an ayah finishes (Playing → Idle) it asks [next]
 * which ayah to continue with, so the reader can stop the chain (for
 * example when it leaves Read mode).
 */
internal class AyahAudioController(
    private val audio: RecitationAudio,
    scope: CoroutineScope,
    private val next: (AyahRef) -> AyahRef? = { null },
) {
    val state: StateFlow<PlaybackState> = audio.state

    init {
        scope.launch {
            var previous: PlaybackState = audio.state.value
            audio.state.collect { current ->
                val finished = previous as? PlaybackState.Playing
                previous = current
                if (finished != null && current is PlaybackState.Idle) {
                    next(finished.ayah)?.let(audio::play)
                }
            }
        }
    }

    fun toggle(ayah: AyahRef) {
        when (val current = audio.state.value) {
            is PlaybackState.Playing -> if (current.ayah == ayah) audio.pause() else audio.play(ayah)
            is PlaybackState.Loading -> if (current.ayah == ayah) audio.stop() else audio.play(ayah)
            else -> audio.play(ayah)
        }
    }

    fun stop() {
        audio.stop()
    }
}

/** What the play button of [ayah] shows. */
internal enum class AyahAudioButton { PLAY, LOADING, PAUSE, FAILED }

/** The one ayah whose button differs from "play", and how; [ayah] is null when nothing plays. */
internal data class AyahAudioStatus(val ayah: AyahRef? = null, val button: AyahAudioButton = AyahAudioButton.PLAY) {
    fun buttonFor(surah: Int, ayahNumber: Int): AyahAudioButton =
        if (ayah != null && ayah.surah == surah && ayah.ayah == ayahNumber) button else AyahAudioButton.PLAY
}

internal fun PlaybackState.toStatus(): AyahAudioStatus = when (this) {
    PlaybackState.Idle -> AyahAudioStatus()
    is PlaybackState.Loading -> AyahAudioStatus(ayah, AyahAudioButton.LOADING)
    is PlaybackState.Playing -> AyahAudioStatus(ayah, AyahAudioButton.PAUSE)
    is PlaybackState.Paused -> AyahAudioStatus(ayah, AyahAudioButton.PLAY)
    is PlaybackState.Failed -> AyahAudioStatus(ayah, AyahAudioButton.FAILED)
}

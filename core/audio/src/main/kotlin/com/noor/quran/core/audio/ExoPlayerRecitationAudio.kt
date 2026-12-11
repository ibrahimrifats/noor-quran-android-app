package com.noor.quran.core.audio

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.noor.quran.core.common.NoorLog
import com.noor.quran.core.model.AyahRef
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Media3 ExoPlayer implementation of [RecitationAudio] driven by [SourceFailover].
 * Plays per-ayah MP3s from EveryAyah first and fails over to the backup CDN automatically.
 */
public class ExoPlayerRecitationAudio(
    context: Context,
    private val sourcesProvider: suspend () -> Pair<List<String>, Long>,
) : RecitationAudio {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    override val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private var player: ExoPlayer? = null
    private var failover: SourceFailover? = null
    private var currentAyah: AyahRef? = null
    private var positionTicker: Job? = null

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            val ayah = currentAyah ?: return
            if (isPlaying) {
                failover?.onPlaybackStarted()
                _state.value = PlaybackState.Playing(ayah, player?.currentPosition ?: 0L)
                startPositionTicker(ayah)
            } else {
                stopPositionTicker()
                val p = player
                if (p != null && p.playbackState == Player.STATE_READY && !p.playWhenReady) {
                    _state.value = PlaybackState.Paused(ayah)
                }
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                stopPositionTicker()
                failover?.stop()
                currentAyah = null
                _state.value = PlaybackState.Idle
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            NoorLog.w(TAG, "Audio playback error, trying next source", error)
            stopPositionTicker()
            failover?.onSourceError()
        }
    }

    override fun play(ayah: AyahRef) {
        scope.launch {
            val existing = player
            if (currentAyah == ayah && existing != null && _state.value is PlaybackState.Paused) {
                existing.play()
                return@launch
            }

            stopInternal()
            currentAyah = ayah
            _state.value = PlaybackState.Loading(ayah, sourceIndex = 0)

            // Sources come only from app-config (bundled copy first launch): no second list here (INVARIANTS #8).
            val (sources, timeoutMs) = runCatching { sourcesProvider() }.getOrNull() ?: (emptyList<String>() to 0L)
            if (sources.isEmpty()) {
                NoorLog.w(TAG, "No audio sources in app-config")
                _state.value = PlaybackState.Failed(ayah)
                return@launch
            }
            val urls = AyahAudioUrls.forAyah(ayah, sources)
            val exo = ensurePlayer()

            val controller = SourceFailover(
                player = FailoverPlayer { url ->
                    exo.setMediaItem(MediaItem.fromUri(url))
                    exo.prepare()
                    exo.playWhenReady = true
                },
                scope = scope,
                startTimeoutMs = timeoutMs.coerceAtLeast(1_000L),
                onSourceChanged = { idx ->
                    _state.value = PlaybackState.Loading(ayah, sourceIndex = idx)
                },
                onExhausted = {
                    stopPositionTicker()
                    _state.value = PlaybackState.Failed(ayah)
                },
            )
            failover = controller
            controller.play(urls)
        }
    }

    override fun pause() {
        scope.launch {
            player?.pause()
        }
    }

    override fun stop() {
        scope.launch {
            stopInternal()
            _state.value = PlaybackState.Idle
        }
    }

    private fun stopInternal() {
        stopPositionTicker()
        failover?.stop()
        failover = null
        currentAyah = null
        player?.stop()
        player?.clearMediaItems()
    }

    private fun ensurePlayer(): ExoPlayer {
        player?.let { return it }
        val attrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .build()
        return ExoPlayer.Builder(appContext)
            .setAudioAttributes(attrs, /* handleAudioFocus = */ true)
            .build()
            .also {
                it.addListener(listener)
                player = it
            }
    }

    private fun startPositionTicker(ayah: AyahRef) {
        stopPositionTicker()
        positionTicker = scope.launch {
            while (isActive) {
                val pos = player?.currentPosition ?: 0L
                _state.value = PlaybackState.Playing(ayah, pos)
                delay(200L)
            }
        }
    }

    private fun stopPositionTicker() {
        positionTicker?.cancel()
        positionTicker = null
    }

    private companion object {
        const val TAG = "Noor/Audio"
    }
}

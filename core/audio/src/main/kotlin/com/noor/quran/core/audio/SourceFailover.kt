package com.noor.quran.core.audio

import com.noor.quran.core.common.NoorLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The slice of a media player that failover drives (Media3 in the app, a fake in tests). */
public fun interface FailoverPlayer {
    public fun load(url: String)
}

/**
 * Plays from the first of several sources (EveryAyah, then our server) and
 * moves to the next when one fails. A port of the web's
 * apps/web/src/components/reader/audio/source-failover.ts, same rules:
 *
 * - a source errors (DNS, 404, server error): the player calls [onSourceError]
 * - a source hangs (connects, sends nothing): a deadline of [startTimeoutMs]
 *   catches it, armed only while a next source exists, so the last source
 *   may take as long as it needs
 * - the OS refusing playback (audio focus) is not a source fault: the player
 *   simply never reports an error for it, so no failover happens
 *
 * Not thread-safe: call it from one thread (the main thread, like the player).
 */
public class SourceFailover(
    private val player: FailoverPlayer,
    private val scope: CoroutineScope,
    private val startTimeoutMs: Long,
    private val onSourceChanged: (index: Int) -> Unit = {},
    private val onExhausted: () -> Unit,
) {
    private var sources: List<String> = emptyList()
    private var index = 0
    private var deadline: Job? = null

    public fun play(urls: List<String>) {
        sources = urls
        index = 0
        load()
    }

    public fun stop() {
        clearDeadline()
        sources = emptyList()
    }

    /** The player started making sound: the current source works. */
    public fun onPlaybackStarted() {
        clearDeadline()
    }

    /** The player could not load the current source. */
    public fun onSourceError() {
        next()
    }

    private fun load() {
        clearDeadline()
        if (sources.isEmpty()) return
        onSourceChanged(index)
        player.load(sources[index])
        if (index < sources.lastIndex) {
            deadline = scope.launch {
                delay(startTimeoutMs)
                NoorLog.i(TAG, "source ${index + 1} did not start in ${startTimeoutMs}ms")
                next()
            }
        }
    }

    private fun next() {
        if (sources.isEmpty()) return
        if (index >= sources.lastIndex) {
            clearDeadline()
            sources = emptyList()
            onExhausted()
            return
        }
        index += 1
        load()
    }

    private fun clearDeadline() {
        deadline?.cancel()
        deadline = null
    }

    private companion object {
        const val TAG = "Noor/Audio"
    }
}

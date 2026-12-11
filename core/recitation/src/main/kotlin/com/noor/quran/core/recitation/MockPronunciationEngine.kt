package com.noor.quran.core.recitation

import com.noor.quran.core.model.AyahRef
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first

/**
 * Stand-in used until the SDK adapter lands, and in previews and tests. It
 * opens no microphone and judges nothing: it only walks through the states
 * a screen must handle (listening, then ended).
 */
public class MockPronunciationEngine : PronunciationEngine {
    private var ready = false
    private val stopped = MutableStateFlow(false)

    override suspend fun prepare(onProgress: (Float) -> Unit) {
        onProgress(1f)
        ready = true
    }

    override fun isReady(): Boolean = ready

    override fun start(ayat: List<AyahRef>, options: RecitationOptions): Flow<RecitationEvent> = callbackFlow {
        stopped.value = false
        trySend(RecitationEvent.Listening)
        stopped.first { it }
        trySend(RecitationEvent.Ended)
        close()
        awaitClose()
    }

    override fun stop() {
        stopped.value = true
    }

    override fun cancel() {
        stopped.value = true
    }
}

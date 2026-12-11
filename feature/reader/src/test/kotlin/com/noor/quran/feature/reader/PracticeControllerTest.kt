package com.noor.quran.feature.reader

import com.noor.quran.core.model.AyahRef
import com.noor.quran.core.recitation.MockPronunciationEngine
import com.noor.quran.core.recitation.PronunciationEngine
import com.noor.quran.core.recitation.RecitationEvent
import com.noor.quran.core.recitation.RecitationOptions
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Port of iOS `PracticeControllerTests`. */
@OptIn(ExperimentalCoroutinesApi::class)
class PracticeControllerTest {
    @Test
    fun transitionsThroughListeningAndEndedWithMockEngine() = runTest {
        val activity = FakeActivityStore()
        val controller = PracticeController(MockPronunciationEngine(), activity, backgroundScope)

        assertEquals(PracticePhase.Idle, controller.state.value.phase)
        controller.start(surah = 112, ayahNumbers = listOf(1, 2, 3, 4))
        runCurrent()
        assertEquals(PracticePhase.Listening, controller.state.value.phase)

        controller.stop()
        runCurrent()
        assertEquals(PracticePhase.Ended, controller.state.value.phase)
        assertEquals(1, activity.current.stats().totalPracticeSessions)
    }

    @Test
    fun reportsPermissionDeniedWithoutStartingEngine() = runTest {
        val engine = MockPronunciationEngine()
        val controller = PracticeController(engine, null, backgroundScope)

        controller.start(surah = 1, ayahNumbers = listOf(1), permissionGranted = false)
        runCurrent()
        assertEquals(PracticePhase.PermissionDenied, controller.state.value.phase)
        assertFalse(engine.isReady())
    }

    @Test
    fun downloadBarStartsAsOpeningAndNeverMovesBack() = runTest {
        val engine = DownloadingEngine(listOf(0.4f, 0.2f, 0.6f))
        val controller = PracticeController(engine, null, backgroundScope)

        controller.start(surah = 1, ayahNumbers = listOf(1))
        runCurrent()
        assertEquals(PracticePhase.Preparing(0.6f), controller.state.value.phase)

        controller.showDownload(0.5f)
        assertEquals(PracticePhase.Preparing(0.6f), controller.state.value.phase)

        engine.release()
        runCurrent()
        assertEquals(PracticePhase.Listening, controller.state.value.phase)
        controller.showDownload(0.9f) // a late report after the take began changes nothing
        assertEquals(PracticePhase.Listening, controller.state.value.phase)
    }

    @Test
    fun opensAModelOnDiskWithoutAProgressValue() = runTest {
        val engine = DownloadingEngine(emptyList())
        val controller = PracticeController(engine, null, backgroundScope)
        controller.start(surah = 1, ayahNumbers = listOf(1))
        runCurrent()
        assertEquals(PracticePhase.Preparing(null), controller.state.value.phase)
    }

    @Test
    fun handlesCheckingChecksAndResetWithFakeEngine() = runTest {
        val engine = ScriptedChecksEngine()
        val controller = PracticeController(engine, null, backgroundScope)

        controller.start(surah = 1, ayahNumbers = listOf(2), showUnvalidatedChecks = true)
        runCurrent()
        assertEquals(RecitationOptions(showsUnvalidatedChecks = true), engine.lastOptions)
        assertEquals(2, controller.state.value.checkedAyah)

        engine.send(RecitationEvent.Listening)
        runCurrent()
        assertEquals(PracticePhase.Listening, controller.state.value.phase)

        engine.send(RecitationEvent.Checking)
        runCurrent()
        assertEquals(PracticePhase.Checking, controller.state.value.phase)

        engine.send(RecitationEvent.Checks(SAMPLE_CHECKS, SAMPLE_TOKENS))
        engine.send(RecitationEvent.Ended)
        engine.finish()
        runCurrent()

        val state = controller.state.value
        assertEquals(PracticePhase.Ended, state.phase)
        assertTrue(state.didReceiveChecks)
        assertEquals(SAMPLE_CHECKS, state.checks)
        assertEquals(SAMPLE_TOKENS, state.checkTokens)

        controller.reset()
        val reset = controller.state.value
        assertEquals(PracticePhase.Idle, reset.phase)
        assertTrue(reset.checks.isEmpty())
        assertTrue(reset.checkTokens.isEmpty())
        assertNull(reset.checkedAyah)
        assertFalse(reset.didReceiveChecks)
    }
}

private class ScriptedChecksEngine : PronunciationEngine {
    var lastOptions: RecitationOptions? = null
    private var channel = Channel<RecitationEvent>(Channel.UNLIMITED)

    override suspend fun prepare(onProgress: (Float) -> Unit) = onProgress(1f)

    override fun isReady(): Boolean = true

    override fun start(ayat: List<AyahRef>, options: RecitationOptions): Flow<RecitationEvent> {
        lastOptions = options
        channel = Channel(Channel.UNLIMITED)
        return channel.receiveAsFlow()
    }

    fun send(event: RecitationEvent) {
        channel.trySend(event)
    }

    fun finish() {
        channel.close()
    }

    override fun stop() = Unit

    override fun cancel() = finish()
}

/** Reports some download values, then waits until the test releases it. */
private class DownloadingEngine(private val reports: List<Float>) : PronunciationEngine {
    private val gate = CompletableDeferred<Unit>()
    private var ready = false

    override suspend fun prepare(onProgress: (Float) -> Unit) {
        reports.forEach(onProgress)
        gate.await()
        ready = true
        onProgress(1f)
    }

    fun release() {
        gate.complete(Unit)
    }

    override fun isReady(): Boolean = ready

    override fun start(ayat: List<AyahRef>, options: RecitationOptions): Flow<RecitationEvent> =
        flowOf(RecitationEvent.Listening)

    override fun stop() = Unit

    override fun cancel() = Unit
}

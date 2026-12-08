package com.noor.quran.core.audio

import com.noor.quran.core.model.AyahRef
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SourceFailoverTest {
    private val urls = AyahAudioUrls.forAyah(AyahRef(2, 255), listOf("https://everyayah.com/data/A", "https://backup.test/A/"))

    private class Harness(scope: TestScope) {
        val loaded = mutableListOf<String>()
        var exhausted = false
        val failover = SourceFailover({ loaded += it }, scope.backgroundScope, startTimeoutMs = 8_000) { exhausted = true }
    }

    @Test fun buildsEveryAyahFileNames() {
        assertEquals(listOf("https://everyayah.com/data/A/002255.mp3", "https://backup.test/A/002255.mp3"), urls)
    }

    @Test fun movesToTheBackupOnError() = runTest {
        val h = Harness(this)
        h.failover.play(urls)
        h.failover.onSourceError()
        assertEquals(urls, h.loaded)
    }

    @Test fun movesToTheBackupWhenTheFirstSourceHangs() = runTest {
        val h = Harness(this)
        h.failover.play(urls)
        advanceTimeBy(8_001)
        runCurrent()
        assertEquals(urls, h.loaded)
    }

    @Test fun aSourceThatStartsIsKept() = runTest {
        val h = Harness(this)
        h.failover.play(urls)
        h.failover.onPlaybackStarted()
        advanceTimeBy(60_000)
        assertEquals(urls.take(1), h.loaded)
    }

    @Test fun theLastSourceHasNoDeadlineAndItsErrorEndsPlayback() = runTest {
        val h = Harness(this)
        h.failover.play(urls)
        h.failover.onSourceError()
        advanceTimeBy(60_000)
        assertEquals(2, h.loaded.size)
        h.failover.onSourceError()
        assertTrue(h.exhausted)
    }
}

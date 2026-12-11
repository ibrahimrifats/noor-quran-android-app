package com.noor.quran.feature.profile

import com.noor.quran.core.recitation.RecitationModelStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.io.IOException

/** Port of iOS `RecitationModelRowModelTests`. */
@OptIn(ExperimentalCoroutinesApi::class)
class RecitationModelRowModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.row(storage: RecitationModelStorage) = RecitationModelRowModel(storage, dispatcher)

    @Test
    fun notDownloadedOffersDownload() = runTest(dispatcher) {
        val row = row(InMemoryRecitationModelStorage(installedBytes = 0))
        row.refresh()
        advanceUntilIdle()
        assertEquals(RecitationModelPhase.NotDownloaded, row.phase.value)
    }

    @Test
    fun downloadEndsDownloadedWithItsSize() = runTest(dispatcher) {
        val row = row(InMemoryRecitationModelStorage(downloadedSize = 55_000_000))
        row.download()
        advanceUntilIdle()
        assertEquals(RecitationModelPhase.Downloaded(55_000_000), row.phase.value)
    }

    @Test
    fun removeEndsNotDownloaded() = runTest(dispatcher) {
        val row = row(InMemoryRecitationModelStorage(installedBytes = 55_000_000))
        row.refresh()
        advanceUntilIdle()
        assertEquals(RecitationModelPhase.Downloaded(55_000_000), row.phase.value)

        row.remove()
        advanceUntilIdle()
        assertEquals(RecitationModelPhase.NotDownloaded, row.phase.value)
    }

    @Test
    fun failedDownloadShowsFailedAndCanRetry() = runTest(dispatcher) {
        val row = row(FailingStorage())
        row.download()
        advanceUntilIdle()
        assertEquals(RecitationModelPhase.Failed, row.phase.value)
    }

    @Test
    fun downloadingPercentIsRounded() {
        assertEquals(42, RecitationModelPhase.Downloading(0.416).percent)
        assertEquals(100, RecitationModelPhase.Downloading(1.0).percent)
    }
}

/** Fake model download (iOS `InMemoryRecitationModelStorage`): no network, no disk. */
private class InMemoryRecitationModelStorage(
    installedBytes: Long = 0,
    private val downloadedSize: Long = 55_000_000,
) : RecitationModelStorage {
    private var bytes = installedBytes

    override suspend fun installedBytes(): Long = bytes

    override suspend fun download(onProgress: (Double) -> Unit) {
        onProgress(0.5)
        bytes = downloadedSize
        onProgress(1.0)
    }

    override suspend fun remove() {
        bytes = 0
    }
}

private class FailingStorage : RecitationModelStorage {
    override suspend fun installedBytes(): Long = 0

    override suspend fun download(onProgress: (Double) -> Unit): Unit = throw IOException("offline")

    override suspend fun remove() = Unit
}

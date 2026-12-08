package com.noor.quran.core.data

import com.noor.quran.core.data.adapters.CachedQuranDataFiles
import com.noor.quran.core.data.ports.DataUnavailableException
import com.noor.quran.core.network.HttpResponse
import com.noor.quran.core.storage.InMemoryFileStore
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CachedQuranDataFilesTest {
    private val path = "arabic/1.json"
    private val body = "{}".encodeToByteArray()
    private val config = FixedConfig(testConfig("https://storage.test/quran", "https://site.test/quran"))

    private fun files(http: FakeHttp, cache: InMemoryFileStore = InMemoryFileStore(), downloads: InMemoryFileStore = InMemoryFileStore(), now: Long = 0) =
        CachedQuranDataFiles(config, http, cache, downloads, maxAgeMs = 1_000, now = { now })

    @Test fun triesHostsInOrderAndCachesTheAnswer() = runTest {
        val http = FakeHttp(mapOf("https://site.test/quran/$path" to HttpResponse.Ok(body, "\"e1\"")))
        val cache = InMemoryFileStore()

        assertArrayEquals(body, files(http, cache).get(path))
        assertEquals(listOf("https://storage.test/quran/$path", "https://site.test/quran/$path"), http.requested.map { it.url })
        assertEquals("\"e1\"", cache.read(path)!!.etag)
    }

    @Test fun aKeptDownloadNeverTouchesTheNetwork() = runTest {
        val http = FakeHttp(emptyMap())
        val downloads = InMemoryFileStore().apply { write(path, body, null) }
        assertArrayEquals(body, files(http, downloads = downloads).get(path))
        assertTrue(http.requested.isEmpty())
    }

    @Test fun offlineFallsBackToAStaleCopy() = runTest {
        val cache = InMemoryFileStore(clock = { 0 }).apply { write(path, body, "\"old\"") }
        val http = FakeHttp(emptyMap())
        assertArrayEquals(body, files(http, cache, now = 10_000).get(path))
        assertEquals("\"old\"", http.requested.first().etag)
    }

    @Test(expected = DataUnavailableException::class)
    fun failsOnlyWithNoCopyAnywhere() = runTest {
        files(FakeHttp(emptyMap())).get(path)
    }
}

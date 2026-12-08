package com.noor.quran.core.network

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RetryingHttpClientTest {
    private class ScriptedClient(vararg answers: HttpResponse) : HttpClient {
        private val queue = ArrayDeque(answers.toList())
        var calls = 0

        override suspend fun get(request: HttpRequest): HttpResponse {
            calls++
            return queue.removeFirst()
        }
    }

    @Test fun retriesServerErrorsThenSucceeds() = runTest {
        val inner = ScriptedClient(HttpResponse.Failed(503), HttpResponse.Failed(null), HttpResponse.Ok(byteArrayOf(1), null))
        val response = RetryingHttpClient(inner).get(HttpRequest("https://x.org/a.json"))
        assertTrue(response is HttpResponse.Ok)
        assertEquals(3, inner.calls)
    }

    @Test fun neverRetriesNotFound() = runTest {
        val inner = ScriptedClient(HttpResponse.Failed(404))
        RetryingHttpClient(inner).get(HttpRequest("https://x.org/a.json"))
        assertEquals(1, inner.calls)
    }

    @Test fun givesUpAfterThreeRetries() = runTest {
        val inner = ScriptedClient(*Array(4) { HttpResponse.Failed(500) })
        val response = RetryingHttpClient(inner).get(HttpRequest("https://x.org/a.json"))
        assertEquals(HttpResponse.Failed(500), response)
        assertEquals(4, inner.calls)
    }
}

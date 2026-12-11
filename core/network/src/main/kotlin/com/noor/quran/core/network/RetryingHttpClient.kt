package com.noor.quran.core.network

import com.noor.quran.core.common.NoorLog
import kotlinx.coroutines.delay

/**
 * Retries failures that may pass (offline, 429, 5xx) after 1 s, 2 s and 4 s,
 * then gives up so the caller can show its cached copy (exponential backoff;
 * the contract allows at most 3 retries so a struggling server isn't hammered).
 * A decorator: it wraps any [HttpClient] and changes nothing else.
 */
public class RetryingHttpClient(
    private val inner: HttpClient,
    private val delaysMs: List<Long> = listOf(1_000, 2_000, 4_000),
) : HttpClient {
    override suspend fun get(request: HttpRequest): HttpResponse {
        var response = inner.get(request)
        for (wait in delaysMs) {
            if (response !is HttpResponse.Failed || !response.isRetryable) return response
            NoorLog.d(TAG, "retry in ${wait}ms (status ${response.status})")
            delay(wait)
            response = inner.get(request)
        }
        return response
    }

    override suspend fun post(request: HttpPostRequest): HttpResponse = inner.post(request)

    private companion object {
        const val TAG = "Noor/Http"
    }
}

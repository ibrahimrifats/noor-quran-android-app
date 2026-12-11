package com.noor.quran.core.network

/**
 * The only way any module talks to the network. Adapters depend on this
 * interface, so tests use a fake and no test ever opens a socket.
 */
public interface HttpClient {
    /** Never throws for HTTP or network failures: they come back as [HttpResponse.Failed]. */
    public suspend fun get(request: HttpRequest): HttpResponse

    /**
     * Sends a JSON body (Supabase inserts: feedback). Same guarantees as [get].
     * Never retried by [RetryingHttpClient]: a POST is not idempotent.
     */
    public suspend fun post(request: HttpPostRequest): HttpResponse =
        HttpResponse.Failed(null, UnsupportedOperationException("POST not supported by this client"))
}

public class HttpPostRequest(
    public val url: String,
    public val jsonBody: String,
    /** Extra headers, e.g. Supabase `apikey` and `Prefer`. Never put a secret here: the app is public. */
    public val headers: Map<String, String> = emptyMap(),
)

public data class HttpRequest(
    val url: String,
    /** Sent as If-None-Match, so an unchanged file costs a 304 and no body. */
    val etag: String? = null,
)

public sealed interface HttpResponse {
    public class Ok(public val body: ByteArray, public val etag: String?) : HttpResponse

    public data object NotModified : HttpResponse

    /** [status] is null when no HTTP answer arrived (offline, DNS, timeout, TLS). */
    public data class Failed(val status: Int?, val cause: Throwable? = null) : HttpResponse {
        val isNotFound: Boolean get() = status == 404

        /** Worth another try later: no answer, timeout, rate limit or server error. */
        val isRetryable: Boolean get() = status == null || status == 408 || status == 429 || status in 500..599
    }
}

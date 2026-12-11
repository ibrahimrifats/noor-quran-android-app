package com.noor.quran.core.network

import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

/**
 * [HttpClient] backed by OkHttp. Guards every request: HTTPS only (unless
 * the policy allows a debug host), a size cap so a wrong or hostile answer
 * can't fill memory, and no cookies. The User-Agent names the app, never the user.
 */
public class OkHttpHttpClient(
    private val policy: UrlPolicy,
    appVersion: String,
    private val maxBodyBytes: Long = 32L * 1024 * 1024,
    client: OkHttpClient? = null,
) : HttpClient {
    private val userAgent = "NoorQuran-Android/$appVersion"

    private val client: OkHttpClient = client ?: OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(60, TimeUnit.SECONDS)
        .followSslRedirects(true)
        .followRedirects(true)
        .build()

    override suspend fun get(request: HttpRequest): HttpResponse {
        if (!policy.isAllowed(request.url)) return HttpResponse.Failed(null, InsecureUrlException(request.url))

        val okRequest = Request.Builder()
            .url(request.url)
            .header("User-Agent", userAgent)
            .apply { request.etag?.let { header("If-None-Match", it) } }
            .build()

        return execute(okRequest)
    }

    override suspend fun post(request: HttpPostRequest): HttpResponse {
        if (!policy.isAllowed(request.url)) return HttpResponse.Failed(null, InsecureUrlException(request.url))
        val okRequest = Request.Builder()
            .url(request.url)
            .header("User-Agent", userAgent)
            .apply { request.headers.forEach { (name, value) -> header(name, value) } }
            .post(request.jsonBody.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        return execute(okRequest)
    }

    private suspend fun execute(okRequest: Request): HttpResponse {
        return suspendCancellableCoroutine { continuation ->
            val call = client.newCall(okRequest)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(
                object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        continuation.resume(HttpResponse.Failed(null, e))
                    }

                    override fun onResponse(call: Call, response: Response) {
                        continuation.resume(response.use(::toHttpResponse))
                    }
                },
            )
        }
    }

    private fun toHttpResponse(response: Response): HttpResponse = when {
        response.code == 304 -> HttpResponse.NotModified
        !response.isSuccessful -> HttpResponse.Failed(response.code)
        // A redirect may have left HTTPS; the final URL must pass the policy too.
        !policy.isAllowed(response.request.url.toString()) ->
            HttpResponse.Failed(null, InsecureUrlException(response.request.url.toString()))
        else -> readBody(response)
    }

    private fun readBody(response: Response): HttpResponse {
        val body = response.body ?: return HttpResponse.Failed(response.code)
        val declared = body.contentLength()
        if (declared > maxBodyBytes) return HttpResponse.Failed(response.code, IOException("Body too large: $declared bytes"))

        val bytes = body.source().use { source ->
            source.request(maxBodyBytes + 1)
            if (source.buffer.size > maxBodyBytes) return HttpResponse.Failed(response.code, IOException("Body too large"))
            source.readByteArray()
        }
        return HttpResponse.Ok(bytes, response.header("ETag"))
    }
}

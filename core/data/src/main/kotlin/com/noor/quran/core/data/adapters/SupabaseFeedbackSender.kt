package com.noor.quran.core.data.adapters

import com.noor.quran.core.common.NoorLog
import com.noor.quran.core.data.contract.ContractJson
import com.noor.quran.core.data.ports.FeedbackSender
import com.noor.quran.core.model.FeedbackError
import com.noor.quran.core.model.FeedbackException
import com.noor.quran.core.model.FeedbackInput
import com.noor.quran.core.network.HttpClient
import com.noor.quran.core.network.HttpPostRequest
import com.noor.quran.core.network.HttpResponse
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Inserts into Supabase `feedback` (mobile-contract.md §6, insert only) with
 * the publishable key; row-level security allows nothing else.
 * [deviceInfo] holds OS version, app version and model family only: never an
 * identifier (task 023).
 */
public class SupabaseFeedbackSender(
    supabaseUrl: String,
    private val publishableKey: String,
    private val http: HttpClient,
    private val deviceInfo: () -> Map<String, String>,
) : FeedbackSender {
    private val baseUrl = supabaseUrl.trimEnd('/')

    private val isConfigured: Boolean
        get() = baseUrl.startsWith("https://") && !baseUrl.contains("YOUR-PROJECT") && publishableKey.isNotBlank()

    override suspend fun send(feedback: FeedbackInput): Result<Unit> {
        if (!feedback.isValid) return failure(FeedbackError.INVALID_MESSAGE)
        if (!isConfigured) {
            // Local builds without Supabase keys accept feedback so the screen can be tested (same as iOS).
            NoorLog.i("Noor/Feedback", "Supabase not configured; feedback accepted locally")
            return Result.success(Unit)
        }
        val body = FeedbackRow(
            rating = feedback.rating,
            type = feedback.type.rawValue,
            area = feedback.area.rawValue,
            message = feedback.message,
            pagePath = feedback.pagePath,
            deviceInfo = if (feedback.includeDeviceInfo) deviceInfo() else null,
        )
        val request = HttpPostRequest(
            url = "$baseUrl/rest/v1/feedback",
            jsonBody = ContractJson.encodeToString(FeedbackRow.serializer(), body),
            headers = mapOf("apikey" to publishableKey, "Prefer" to "return=minimal"),
        )
        return when (val response = http.post(request)) {
            is HttpResponse.Ok, HttpResponse.NotModified -> Result.success(Unit)
            is HttpResponse.Failed -> failure(if (response.status == 429) FeedbackError.RATE_LIMITED else FeedbackError.SEND_FAILED)
        }
    }

    private fun failure(error: FeedbackError): Result<Unit> = Result.failure(FeedbackException(error))
}

/** Checks validation only and keeps what was sent; for tests and previews. */
public class InMemoryFeedbackSender : FeedbackSender {
    public val sent: MutableList<FeedbackInput> = mutableListOf()

    override suspend fun send(feedback: FeedbackInput): Result<Unit> {
        if (!feedback.isValid) return Result.failure(FeedbackException(FeedbackError.INVALID_MESSAGE))
        sent += feedback
        return Result.success(Unit)
    }
}

@Serializable
internal data class FeedbackRow(
    val rating: Int,
    val type: String,
    val area: String,
    val message: String,
    @SerialName("page_path") val pagePath: String,
    @SerialName("device_info") val deviceInfo: Map<String, String>? = null,
)

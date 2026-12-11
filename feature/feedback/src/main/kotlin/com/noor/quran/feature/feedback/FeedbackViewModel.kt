package com.noor.quran.feature.feedback

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noor.quran.core.data.ports.FeedbackSender
import com.noor.quran.core.model.FeedbackArea
import com.noor.quran.core.model.FeedbackError
import com.noor.quran.core.model.FeedbackException
import com.noor.quran.core.model.FeedbackInput
import com.noor.quran.core.model.FeedbackType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Which iOS error line the form shows; the screen turns it into text. */
public enum class FeedbackProblem { MESSAGE_TOO_LONG, CONTENT_REQUIRED, TOO_FAST, FAILED }

public data class FeedbackUiState(
    val rating: Int = 5,
    val type: FeedbackType = FeedbackType.IDEA,
    val area: FeedbackArea = FeedbackArea.READER,
    val message: String = "",
    val includeDeviceInfo: Boolean = true,
    val isSending: Boolean = false,
    val isSent: Boolean = false,
    val problem: FeedbackProblem? = null,
) {
    val remainingCharacters: Int get() = (FeedbackInput.MAX_MESSAGE_LENGTH - message.length).coerceAtLeast(0)

    val canSubmit: Boolean
        get() = !isSending && message.isNotBlank() && message.length <= FeedbackInput.MAX_MESSAGE_LENGTH
}

/** iOS `FeedbackViewModel`. [pagePath] names the screen it was opened from ("dashboard", "profile"). */
public class FeedbackViewModel(
    private val sender: FeedbackSender,
    private val pagePath: String,
) : ViewModel() {
    private val state = MutableStateFlow(FeedbackUiState())
    public val uiState: StateFlow<FeedbackUiState> = state.asStateFlow()

    public fun setRating(stars: Int) {
        state.update { it.copy(rating = stars.coerceIn(1, 5)) }
    }

    public fun setType(type: FeedbackType) {
        state.update { it.copy(type = type) }
    }

    public fun setMessage(message: String) {
        state.update { it.copy(message = message) }
    }

    public fun setIncludeDeviceInfo(include: Boolean) {
        state.update { it.copy(includeDeviceInfo = include) }
    }

    public fun submit() {
        val current = state.value
        if (current.isSending) return
        val input = FeedbackInput(
            rating = current.rating,
            type = current.type,
            area = current.area,
            message = current.message,
            includeDeviceInfo = current.includeDeviceInfo,
            pagePath = pagePath,
        )
        if (!input.isValid) {
            val problem = if (current.message.length > FeedbackInput.MAX_MESSAGE_LENGTH) {
                FeedbackProblem.MESSAGE_TOO_LONG
            } else {
                FeedbackProblem.CONTENT_REQUIRED
            }
            state.update { it.copy(problem = problem) }
            return
        }
        state.update { it.copy(problem = null, isSending = true) }
        viewModelScope.launch {
            val result = try {
                sender.send(input)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
            state.update { s ->
                result.fold(
                    onSuccess = { s.copy(isSending = false, isSent = true) },
                    onFailure = { s.copy(isSending = false, problem = problemFor(it)) },
                )
            }
        }
    }

    private fun problemFor(error: Throwable): FeedbackProblem =
        if ((error as? FeedbackException)?.error == FeedbackError.RATE_LIMITED) FeedbackProblem.TOO_FAST else FeedbackProblem.FAILED
}

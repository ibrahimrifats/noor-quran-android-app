package com.noor.quran.feature.feedback

import com.noor.quran.core.data.ports.FeedbackSender
import com.noor.quran.core.model.FeedbackArea
import com.noor.quran.core.model.FeedbackError
import com.noor.quran.core.model.FeedbackException
import com.noor.quran.core.model.FeedbackInput
import com.noor.quran.core.model.FeedbackType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FeedbackViewModelTest {
    /** Records what was sent and answers with [answer]. */
    private class FakeSender(private val answer: () -> Result<Unit> = { Result.success(Unit) }) : FeedbackSender {
        val sent = mutableListOf<FeedbackInput>()

        override suspend fun send(feedback: FeedbackInput): Result<Unit> {
            sent += feedback
            return answer()
        }
    }

    @Before fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun startsWithIosDefaults() {
        val state = FeedbackViewModel(FakeSender(), "dashboard").uiState.value
        assertEquals(5, state.rating)
        assertEquals(FeedbackType.IDEA, state.type)
        assertEquals(FeedbackArea.READER, state.area)
        assertTrue(state.includeDeviceInfo)
        assertEquals(FeedbackInput.MAX_MESSAGE_LENGTH, state.remainingCharacters)
        assertFalse(state.canSubmit)
    }

    @Test fun cannotSubmitABlankOrTooLongMessage() {
        val vm = FeedbackViewModel(FakeSender(), "dashboard")
        vm.setMessage("   ")
        assertFalse(vm.uiState.value.canSubmit)
        vm.setMessage("a".repeat(FeedbackInput.MAX_MESSAGE_LENGTH + 1))
        assertFalse(vm.uiState.value.canSubmit)
        assertEquals(0, vm.uiState.value.remainingCharacters)
        vm.setMessage("Great app!")
        assertTrue(vm.uiState.value.canSubmit)
        assertEquals(FeedbackInput.MAX_MESSAGE_LENGTH - 10, vm.uiState.value.remainingCharacters)
    }

    @Test fun invalidInputShowsTheMatchingErrorAndSendsNothing() = runTest {
        val sender = FakeSender()
        val vm = FeedbackViewModel(sender, "dashboard")
        vm.setMessage("  ")
        vm.submit()
        assertEquals(FeedbackProblem.CONTENT_REQUIRED, vm.uiState.value.problem)
        vm.setMessage("a".repeat(1001))
        vm.submit()
        advanceUntilIdle()
        assertEquals(FeedbackProblem.MESSAGE_TOO_LONG, vm.uiState.value.problem)
        assertTrue(sender.sent.isEmpty())
    }

    @Test fun sendsTheFormWithItsPagePathAndShowsThanks() = runTest {
        val sender = FakeSender()
        val vm = FeedbackViewModel(sender, "profile")
        vm.setRating(4)
        vm.setType(FeedbackType.PRAISE)
        vm.setIncludeDeviceInfo(false)
        vm.setMessage("  Great app!  ")
        vm.submit()
        assertTrue(vm.uiState.value.isSending)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertTrue(state.isSent)
        assertFalse(state.isSending)
        assertNull(state.problem)
        val input = sender.sent.single()
        assertEquals(4, input.rating)
        assertEquals(FeedbackType.PRAISE, input.type)
        assertEquals(FeedbackArea.READER, input.area)
        assertEquals("Great app!", input.message)
        assertFalse(input.includeDeviceInfo)
        assertEquals("profile", input.pagePath)
    }

    @Test fun rateLimitedShowsTooFast() = runTest {
        val vm = FeedbackViewModel(FakeSender { Result.failure(FeedbackException(FeedbackError.RATE_LIMITED)) }, "dashboard")
        vm.setMessage("hello")
        vm.submit()
        advanceUntilIdle()
        assertEquals(FeedbackProblem.TOO_FAST, vm.uiState.value.problem)
        assertFalse(vm.uiState.value.isSent)
        assertFalse(vm.uiState.value.isSending)
    }

    @Test fun anyOtherFailureShowsFailed() = runTest {
        for (error in listOf(FeedbackError.SEND_FAILED, FeedbackError.NOT_CONFIGURED, FeedbackError.INVALID_MESSAGE)) {
            val vm = FeedbackViewModel(FakeSender { Result.failure(FeedbackException(error)) }, "dashboard")
            vm.setMessage("hello")
            vm.submit()
            advanceUntilIdle()
            assertEquals(FeedbackProblem.FAILED, vm.uiState.value.problem)
        }
    }

    @Test fun aThrowingSenderShowsFailedInsteadOfCrashing() = runTest {
        val vm = FeedbackViewModel(FakeSender { throw IllegalStateException("offline") }, "dashboard")
        vm.setMessage("hello")
        vm.submit()
        advanceUntilIdle()
        assertEquals(FeedbackProblem.FAILED, vm.uiState.value.problem)
    }

    @Test fun aSecondTapWhileSendingSendsOnce() = runTest {
        val sender = FakeSender()
        val vm = FeedbackViewModel(sender, "dashboard")
        vm.setMessage("hello")
        vm.submit()
        vm.submit()
        advanceUntilIdle()
        assertEquals(1, sender.sent.size)
    }

    @Test fun ratingIsClampedToOneThroughFive() {
        val vm = FeedbackViewModel(FakeSender(), "dashboard")
        vm.setRating(0)
        assertEquals(1, vm.uiState.value.rating)
        vm.setRating(9)
        assertEquals(5, vm.uiState.value.rating)
    }
}

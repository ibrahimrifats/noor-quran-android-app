package com.noor.quran.core.data.ports

import com.noor.quran.core.model.AppUser
import com.noor.quran.core.model.AyahRef
import com.noor.quran.core.model.FeedbackInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Sends feedback to Supabase (`feedback` insert only, task 023). */
public interface FeedbackSender {
    /** Fails with [com.noor.quran.core.model.FeedbackException] (invalid, rate limited, not sent). */
    public suspend fun send(feedback: FeedbackInput): Result<Unit>
}

/**
 * Optional sign-in through Supabase Auth (task 019, Architect review).
 * Reading never requires it. The Google adapter is added only after the
 * maintainer approves task 019's plan; until then [SignedOutAuthSession].
 */
public interface AuthSession {
    public val user: StateFlow<AppUser?>

    /** True when sign-in can be offered (keys configured and the adapter approved). */
    public val isAvailable: Boolean

    public suspend fun signOut()
}

/** Never signed in; sign-in is not offered. Used until task 019 lands, and in tests. */
public class SignedOutAuthSession : AuthSession {
    private val state = MutableStateFlow<AppUser?>(null)
    override val user: StateFlow<AppUser?> = state.asStateFlow()
    override val isAvailable: Boolean = false

    override suspend fun signOut() {
        state.value = null
    }
}

/** Whether the system lets the app show reminders. */
public enum class ReminderAuthorization { NOT_DETERMINED, ALLOWED, DENIED }

/**
 * One local notification. Repeats daily at [hour]:[minute] when [dayKey] is
 * null, else fires once on that local day (Verse of the Day).
 */
public data class ReminderRequest(
    val id: String,
    val title: String,
    val body: String,
    val hour: Int,
    val minute: Int,
    /** `yyyy-MM-dd` of a one-off reminder; null when it repeats daily. */
    val dayKey: String? = null,
    /** The ayah a tap opens, if any. */
    val ayah: AyahRef? = null,
) {
    val repeatsDaily: Boolean get() = dayKey == null
}

/**
 * Schedules the app's local reminders. Nothing leaves the device. On Android
 * the POST_NOTIFICATIONS prompt needs an Activity, so the screen asks for it
 * (only when the reader turns a reminder on) and this port only reads the answer.
 */
public interface ReminderScheduler {
    public suspend fun authorization(): ReminderAuthorization

    /** Removes every reminder this app scheduled and adds [requests]. Idempotent. */
    public suspend fun replaceAll(requests: List<ReminderRequest>)

    /** Ayat of tapped Verse of the Day notifications, for the root to open. */
    public val taps: Flow<AyahRef>
}

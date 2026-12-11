package com.noor.quran.core.reminders

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.noor.quran.core.common.NoorLog
import com.noor.quran.core.data.ports.ReminderAuthorization
import com.noor.quran.core.data.ports.ReminderRequest
import com.noor.quran.core.data.ports.ReminderScheduler
import com.noor.quran.core.model.AyahRef
import com.noor.quran.core.model.DayKeys
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/**
 * [ReminderScheduler] on WorkManager (iOS `UserNotificationReminderScheduler`).
 * Each request becomes one unique work item tagged [TAG], so [replaceAll]
 * can cancel exactly what this app scheduled. WorkManager keeps work across
 * reboots, so no boot receiver is needed. Nothing leaves the device.
 */
public class WorkManagerReminderScheduler(
    context: Context,
    private val clockMs: () -> Long = System::currentTimeMillis,
    private val timeZone: () -> TimeZone = TimeZone::getDefault,
) : ReminderScheduler {
    private val appContext = context.applicationContext
    private val tapChannel = Channel<AyahRef>(Channel.CONFLATED)

    override val taps: Flow<AyahRef> = tapChannel.receiveAsFlow()

    override suspend fun authorization(): ReminderAuthorization {
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return when {
            granted && NotificationManagerCompat.from(appContext).areNotificationsEnabled() -> ReminderAuthorization.ALLOWED
            granted -> ReminderAuthorization.DENIED
            // On Android 13+ an ungranted permission may simply not have been asked yet.
            else -> ReminderAuthorization.NOT_DETERMINED
        }
    }

    override suspend fun replaceAll(requests: List<ReminderRequest>): Unit = withContext(Dispatchers.IO) {
        val work = WorkManager.getInstance(appContext)
        work.cancelAllWorkByTag(TAG)
        val now = clockMs()
        val zone = timeZone()
        for (request in requests) {
            val delayMs = ReminderDelays.untilFirstFire(request, now, zone) ?: continue
            val input = ReminderWorker.inputFor(request)
            if (request.repeatsDaily) {
                val periodic = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
                    .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                    .setInputData(input)
                    .addTag(TAG)
                    .build()
                work.enqueueUniquePeriodicWork(request.id, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, periodic)
            } else {
                val once = OneTimeWorkRequestBuilder<ReminderWorker>()
                    .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                    .setInputData(input)
                    .addTag(TAG)
                    .build()
                work.enqueueUniqueWork(request.id, ExistingWorkPolicy.REPLACE, once)
            }
        }
        NoorLog.i(LOG_TAG, "scheduled ${requests.size} reminders")
    }

    /**
     * Call from the activity with its launch/new intent: a tapped Verse of the
     * Day carries its ayah, which the root then opens in the reader.
     */
    public fun handleIntent(intent: Intent?) {
        val ayah = ReminderWorker.ayahFrom(intent) ?: return
        tapChannel.trySend(ayah)
    }

    internal companion object {
        const val TAG = "noor-reminder"
        const val LOG_TAG = "Noor/Reminders"
    }
}

/** Pure timing rules, unit-tested without WorkManager. */
public object ReminderDelays {
    /**
     * Milliseconds from [nowMs] to the first time [request] should fire, in
     * local time. A daily reminder whose time has passed today fires
     * tomorrow; a one-off reminder in the past gives null (skip it).
     */
    public fun untilFirstFire(request: ReminderRequest, nowMs: Long, timeZone: TimeZone): Long? {
        val dayKey = request.dayKey
        if (dayKey != null) {
            val at = fireTime(dayKey, request, timeZone) ?: return null
            return (at - nowMs).takeIf { it > 0 }
        }
        val todayKey = DayKeys.of(nowMs, timeZone)
        val today = fireTime(todayKey, request, timeZone) ?: return null
        val next = if (today > nowMs) today else fireTime(DayKeys.addDays(todayKey, 1, timeZone), request, timeZone) ?: return null
        return next - nowMs
    }

    private fun fireTime(dayKey: String, request: ReminderRequest, timeZone: TimeZone): Long? {
        val start = DayKeys.startMs(dayKey, timeZone) ?: return null
        return Calendar.getInstance(timeZone).apply {
            timeInMillis = start
            set(Calendar.HOUR_OF_DAY, request.hour)
            set(Calendar.MINUTE, request.minute)
        }.timeInMillis
    }
}

package com.noor.quran.core.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import com.noor.quran.core.common.NoorLog
import com.noor.quran.core.data.ports.ReminderRequest
import com.noor.quran.core.model.AyahRef
import com.noor.quran.core.i18n.R as I18nR

/**
 * Posts one reminder. The text was written in the reader's language when it
 * was scheduled (the app reschedules after a language change, as on iOS).
 */
internal class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val title = inputData.getString(KEY_TITLE) ?: return Result.success()
        val body = inputData.getString(KEY_BODY).orEmpty()
        if (!canPost()) {
            NoorLog.i(WorkManagerReminderScheduler.LOG_TAG, "notifications off; reminder skipped")
            return Result.success()
        }
        ensureChannel()
        val surah = inputData.getInt(KEY_SURAH, 0)
        val ayah = inputData.getInt(KEY_AYAH, 0)
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_noor_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openAppIntent(surah, ayah))
            .build()
        // Permission checked in canPost(); lint can't see through the helper.
        @Suppress("MissingPermission")
        NotificationManagerCompat.from(applicationContext).notify(id.hashCode(), notification)
        return Result.success()
    }

    private fun canPost(): Boolean {
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return granted && NotificationManagerCompat.from(applicationContext).areNotificationsEnabled()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = applicationContext.getSystemService(NotificationManager::class.java) ?: return
        val name = applicationContext.getString(I18nR.string.onboarding_daily_reminder)
        manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, name, NotificationManager.IMPORTANCE_DEFAULT))
    }

    /** Opens the app's launcher activity; a Verse of the Day also carries its ayah. */
    private fun openAppIntent(surah: Int, ayah: Int): PendingIntent? {
        val launch = applicationContext.packageManager.getLaunchIntentForPackage(applicationContext.packageName) ?: return null
        launch.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        if (surah > 0 && ayah > 0) {
            launch.putExtra(EXTRA_SURAH, surah)
            launch.putExtra(EXTRA_AYAH, ayah)
        }
        // Unique request code per ayah so extras of one notification never replace another's.
        val requestCode = surah * 1_000 + ayah
        return PendingIntent.getActivity(
            applicationContext,
            requestCode,
            launch,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    internal companion object {
        private const val CHANNEL_ID = "noor.reminders"
        private const val KEY_TITLE = "title"
        private const val KEY_BODY = "body"
        private const val KEY_SURAH = "surah"
        private const val KEY_AYAH = "ayah"
        private const val EXTRA_SURAH = "noor.reminder.surah"
        private const val EXTRA_AYAH = "noor.reminder.ayah"

        fun inputFor(request: ReminderRequest): Data = Data.Builder()
            .putString(KEY_TITLE, request.title)
            .putString(KEY_BODY, request.body)
            .putInt(KEY_SURAH, request.ayah?.surah ?: 0)
            .putInt(KEY_AYAH, request.ayah?.ayah ?: 0)
            .build()

        /** The ayah of a tapped Verse of the Day; null for anything else or bad extras. */
        fun ayahFrom(intent: Intent?): AyahRef? {
            if (intent == null) return null
            val surah = intent.getIntExtra(EXTRA_SURAH, 0)
            val ayah = intent.getIntExtra(EXTRA_AYAH, 0)
            // Clear so a rotation or re-delivery doesn't reopen the reader.
            intent.removeExtra(EXTRA_SURAH)
            intent.removeExtra(EXTRA_AYAH)
            return runCatching { AyahRef(surah, ayah) }.getOrNull()
        }
    }
}

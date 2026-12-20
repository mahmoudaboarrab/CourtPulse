package com.courtpulse.app.notifications

import android.Manifest
import android.annotation.SuppressLint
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
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.courtpulse.app.R
import com.courtpulse.app.core.AppLanguage
import com.courtpulse.app.core.SettingsStore
import com.courtpulse.app.core.withLanguage
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton

data class InAppNotice(val title: String, val body: String)

/**
 * Local notification: system notification + in-app banner (so it is still visible when the permission is denied).
 * These are not server pushes: the backend has no notification route and the app uses no Firebase.
 */
@Singleton
class Notifier @Inject constructor(@ApplicationContext private val context: Context) {
    private val ids = AtomicInteger((System.currentTimeMillis() % 100_000).toInt())
    private val _events = MutableSharedFlow<InAppNotice>(extraBufferCapacity = 16)
    val events: SharedFlow<InAppNotice> = _events.asSharedFlow()

    fun createChannels(language: AppLanguage) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val res = context.withLanguage(language)
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(CH_REMINDERS, res.getString(R.string.channel_reminders), NotificationManager.IMPORTANCE_HIGH),
        )
    }

    fun canPost(): Boolean = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun show(title: String, body: String, channel: String) {
        _events.tryEmit(InAppNotice(title, body))
        if (!canPost()) return
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pi = launch?.let {
            PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }
        val n = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .apply { if (pi != null) setContentIntent(pi) }
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(ids.incrementAndGet(), n) }
    }

    companion object {
        const val CH_REMINDERS = "bookings_reminders"
    }
}

/** Shows the "your match is in 1 hour" notice. Scheduled per booking by [WorkManagerReminderScheduler]. */
@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val notifier: Notifier,
    private val settings: SettingsStore,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val court = inputData.getString(KEY_COURT) ?: return Result.failure()
        val range = inputData.getString(KEY_RANGE) ?: return Result.failure()
        // The text follows the language chosen in the app, not the phone's.
        val res = applicationContext.withLanguage(settings.current().language)
        notifier.show(
            title = res.getString(R.string.notif_reminder_title),
            body = res.getString(R.string.notif_reminder_body, court, range),
            channel = Notifier.CH_REMINDERS,
        )
        return Result.success()
    }

    companion object {
        const val KEY_COURT = "court"
        const val KEY_RANGE = "range"
    }
}

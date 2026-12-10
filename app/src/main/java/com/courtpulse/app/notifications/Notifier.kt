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
import com.courtpulse.app.core.withLanguage
import com.courtpulse.app.domain.NotificationRepository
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

/** Local "push": system notification + in-app banner (so it is visible even if permission is denied). */
@Singleton
class Notifier @Inject constructor(@ApplicationContext private val context: Context) {
    private val ids = AtomicInteger((System.currentTimeMillis() % 100_000).toInt())
    private val _events = MutableSharedFlow<InAppNotice>(extraBufferCapacity = 16)
    val events: SharedFlow<InAppNotice> = _events.asSharedFlow()

    fun createChannels(language: AppLanguage) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val res = context.withLanguage(language)
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        listOf(
            CH_BOOKINGS to R.string.channel_bookings,
            CH_REMINDERS to R.string.channel_reminders,
            CH_NO_SHOW to R.string.channel_no_show,
            CH_OWNER to R.string.channel_owner,
            CH_AUTH to R.string.channel_auth,
        ).forEach { (id, name) ->
            nm.createNotificationChannel(NotificationChannel(id, res.getString(name), NotificationManager.IMPORTANCE_HIGH))
        }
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
        const val CH_BOOKINGS = "bookings"
        const val CH_REMINDERS = "bookings_reminders"
        const val CH_NO_SHOW = "no_show"
        const val CH_OWNER = "owner"
        const val CH_AUTH = "auth"
    }
}

/** Fires due 1-hour reminders. Scheduled per booking + every 15 min as a safety net. */
@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val notifications: NotificationRepository,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        notifications.fireDueReminders()
        return Result.success()
    }
}

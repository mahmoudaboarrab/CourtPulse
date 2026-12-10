package com.courtpulse.app.services

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.courtpulse.app.R
import com.courtpulse.app.data.model.Booking

/**
 * إنشاء قنوات الإشعارات وعرض الإشعارات. مشتركة بين Owner وPlayer Module
 * (أبو عرب يقدر يستخدمها عبر [showNotification] مباشرة دون معرفة تفاصيل القنوات الداخلية).
 *
 * Channel "bookings_reminders" مطابق لما هو مسجّل بالفعل في AndroidManifest.xml
 * (meta-data: com.google.firebase.messaging.default_notification_channel_id).
 */
object NotificationHelper {

    const val CHANNEL_BOOKINGS_REMINDERS = "bookings_reminders"
    const val CHANNEL_GENERAL = "general_notifications"

    /** تُستدعى مرة واحدة عند بدء التطبيق (CourtPulseApp.onCreate). إنشاء القنوات متكرر-أمِن (idempotent). */
    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val bookingsChannel = NotificationChannel(
            CHANNEL_BOOKINGS_REMINDERS,
            "تذكيرات الحجوزات",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "تذكير بالحجوزات القادمة قبل الموعد بساعة"
        }

        val generalChannel = NotificationChannel(
            CHANNEL_GENERAL,
            "إشعارات عامة",
            NotificationManager.IMPORTANCE_DEFAULT
        )

        manager.createNotificationChannel(bookingsChannel)
        manager.createNotificationChannel(generalChannel)
    }

    /** يتحقق من صلاحية POST_NOTIFICATIONS على Android 13+ (دائمًا true قبل ذلك). */
    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * API عامة لأبو عرب: عرض إشعار على أي Channel معتمد، سواء من FCM (Foreground/Background)
     * أو من WorkManager (التذكيرات). لا يفعل شيئًا لو الصلاحية غير ممنوحة (لا Crash).
     */
    fun showNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String
    ) {
        // فحص صريح داخل نفس الدالة (Lint: MissingPermission) — على Android 13+ فقط.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return

        val resolvedChannelId = if (channelId == CHANNEL_BOOKINGS_REMINDERS || channelId == CHANNEL_GENERAL) {
            channelId
        } else {
            CHANNEL_GENERAL
        }

        val notification = NotificationCompat.Builder(context, resolvedChannelId)
            .setContentTitle(title)
            .setContentText(body)
            // إصلاح: أيقونة monochrome بدل R.mipmap.ic_launcher (adaptive icon — Crash على Android 8.0).
            .setSmallIcon(R.drawable.ic_notification)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (e: SecurityException) {
            // الصلاحية اتسحبت بين الفحص والعرض — نتجاهل بأمان بدون Crash.
        }
    }

    /** يبني ويعرض إشعار تذكير حجز محدد (يُستدعى من [ReminderWorker]). */
    fun showBookingReminder(context: Context, booking: Booking, fieldName: String) {
        val title = "تذكير بحجزك القادم"
        val body = buildString {
            append(fieldName.ifBlank { "ملعبك" })
            append(" — ")
            append(booking.date)
            append(" ")
            append(booking.startTime)
            append(" • كود الحجز: ")
            append(booking.bookingCode)
        }
        showNotification(
            context = context,
            channelId = CHANNEL_BOOKINGS_REMINDERS,
            notificationId = booking.id.hashCode(),
            title = title,
            body = body
        )
    }
}

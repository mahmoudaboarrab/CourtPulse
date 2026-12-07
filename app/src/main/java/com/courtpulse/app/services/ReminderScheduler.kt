package com.courtpulse.app.services

import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.courtpulse.app.data.model.Booking
import com.courtpulse.app.util.DateTimeUtils
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * جدولة/إلغاء تذكير الحجز قبل الموعد بساعة عبر WorkManager.
 *
 * API عامة لأبو عرب:
 * - [scheduleReminder] عند نجاح إنشاء الحجز (Player Booking Success).
 * - [cancelReminder] عند إلغاء الحجز، لمنع وصول تذكير لحجز أُلغي.
 *
 * اسم العمل الفريد = booking.id، لذلك إعادة الجدولة لنفس الحجز تستبدل القديم تلقائيًا
 * (ExistingWorkPolicy.REPLACE) ولا تكرر الإشعارات.
 */
@Singleton
class ReminderScheduler @Inject constructor(
    private val workManager: WorkManager
) {

    private fun uniqueWorkName(bookingId: String) = "booking_reminder_${bookingId}"

    /**
     * يجدوَل تذكيرًا ليظهر قبل ساعة من موعد الحجز (date + startTime)، بتوقيت [zoneId]
     * (المحلي للجهاز افتراضيًا). يتعامل مع "24:00" باعتبارها منتصف ليل اليوم التالي.
     *
     * لا يجدوَل شيئًا في الحالتين:
     * - الموعد نفسه انتهى فعلاً (DateTimeUtils.isInPast).
     * - وقت التذكير (موعد الحجز - ساعة) نفسه أصبح في الماضي (الحجز خلال أقل من ساعة من الآن) —
     *   تجنبًا لتذكير متأخر بلا فائدة.
     */
    fun scheduleReminder(booking: Booking, zoneId: ZoneId = ZoneId.systemDefault()) {
        if (booking.id.isBlank()) return
        if (DateTimeUtils.isInPast(booking.date, booking.startTime)) return

        val slotDate = DateTimeUtils.parseDate(booking.date)
        val bookingDateTime = if (booking.startTime == DateTimeUtils.END_OF_DAY_TIME) {
            LocalDateTime.of(slotDate.plusDays(1), LocalTime.MIDNIGHT)
        } else {
            LocalDateTime.of(slotDate, DateTimeUtils.parseTimeOrEndOfDay(booking.startTime))
        }

        val bookingInstant = bookingDateTime.atZone(zoneId).toInstant()
        val reminderInstant = bookingInstant.minus(Duration.ofHours(1))
        val now = Instant.now()

        if (reminderInstant.isBefore(now)) return

        val delayMillis = Duration.between(now, reminderInstant).toMillis()

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(
                Data.Builder()
                    .putString(ReminderWorker.KEY_BOOKING_ID, booking.id)
                    .build()
            )
            .build()

        workManager.enqueueUniqueWork(
            uniqueWorkName(booking.id),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    /** يلغي تذكير حجز معيّن. عملية أمِنة حتى لو لا يوجد عمل مجدوَل بهذا الاسم أصلاً. */
    fun cancelReminder(bookingId: String) {
        if (bookingId.isBlank()) return
        workManager.cancelUniqueWork(uniqueWorkName(bookingId))
    }
}

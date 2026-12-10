package com.courtpulse.app.services

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.courtpulse.app.data.model.BookingStatus
import com.courtpulse.app.data.repository.Backend
import com.courtpulse.app.util.DateTimeUtils
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.io.IOException

/**
 * تذكير محلي قبل الحجز بساعة. يُجدوَل عبر [ReminderScheduler] بعد نجاح الحجز.
 * بيعيد قراءة الحجز من الـ Backend (Fake/Remote) لحظة التنفيذ، ولو مبقاش confirmed أو الموعد بدأ مايعرضش حاجة.
 */
@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val backend: Backend
) : CoroutineWorker(context, params) {

    companion object {
        const val KEY_BOOKING_ID = "booking_id"
    }

    override suspend fun doWork(): Result {
        val bookingId = inputData.getString(KEY_BOOKING_ID) ?: return Result.failure()

        val booking = try {
            backend.getBooking(bookingId)
        } catch (e: IOException) {
            return Result.retry()
        } catch (e: Exception) {
            null
        } ?: return Result.success()

        if (booking.status != BookingStatus.CONFIRMED) return Result.success()
        val alreadyStarted = runCatching { DateTimeUtils.isInPast(booking.date, booking.startTime) }.getOrDefault(false)
        if (alreadyStarted) return Result.success()

        val fieldName = booking.fieldName.ifBlank { runCatching { backend.getField(booking.fieldId)?.name }.getOrNull().orEmpty() }
        NotificationHelper.showBookingReminder(
            context = applicationContext,
            booking = booking,
            fieldName = fieldName
        )
        return Result.success()
    }
}

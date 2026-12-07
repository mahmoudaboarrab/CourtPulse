package com.courtpulse.app.services

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.courtpulse.app.data.model.Booking
import com.courtpulse.app.data.model.BookingStatus
import com.courtpulse.app.data.model.Field
import com.google.firebase.firestore.FirebaseFirestore
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.tasks.await

/**
 * يعرض تذكير حجز قبل الموعد بساعة. يُجدوَل عبر [ReminderScheduler] فقط ولا يُستدعى مباشرة.
 *
 * يعيد قراءة الحجز من Firestore لحظة التنفيذ (لا يعتمد فقط على الحالة وقت الجدولة)،
 * ولو تغيّرت حالته عن confirmed (مثلاً أُلغي بعد الجدولة) لا يعرض أي إشعار.
 * يقرأ مباشرة من Collections المشتركة (bookings / fields) بدل الاعتماد على
 * OwnerBookingRepository لأن التذكير يخص اللاعب صاحب الحجز، وليس نطاق Owner فقط.
 */
@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val firestore: FirebaseFirestore
) : CoroutineWorker(context, params) {

    companion object {
        const val KEY_BOOKING_ID = "booking_id"
    }

    override suspend fun doWork(): Result {
        val bookingId = inputData.getString(KEY_BOOKING_ID) ?: return Result.failure()

        val bookingSnapshot = try {
            firestore.collection("bookings").document(bookingId).get().await()
        } catch (e: Exception) {
            // خطأ شبكة مؤقت: نطلب من WorkManager إعادة المحاولة بدل اعتبارها فاشلة نهائيًا.
            return Result.retry()
        }
        val booking = bookingSnapshot.toObject(Booking::class.java) ?: return Result.success()

        // لو الحجز لم يعد confirmed (أُلغي، أو تغيّرت حالته لأي سبب)، لا تعرض تذكيرًا متأخرًا أو خاطئًا.
        if (booking.status != BookingStatus.CONFIRMED) return Result.success()

        val field = try {
            firestore.collection("fields").document(booking.fieldId).get().await()
                .toObject(Field::class.java)
        } catch (e: Exception) {
            null
        }

        NotificationHelper.showBookingReminder(
            context = applicationContext,
            booking = booking,
            fieldName = field?.name.orEmpty()
        )
        return Result.success()
    }
}

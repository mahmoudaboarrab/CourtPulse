package com.courtpulse.app.data.repository

import com.courtpulse.app.data.model.Booking
import com.courtpulse.app.data.model.BookingStatus
import com.courtpulse.app.data.model.User
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Collection: bookings (+ قراءة noShowCount من users عند الحاجة)
 * مسؤول عن حجوزات ملاعب المالك فقط: متابعة، بحث بالكود، تأكيد الدفع، تسجيل الحضور/الغياب، النزاعات.
 */
@Singleton
class OwnerBookingRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {

    private companion object {
        const val BOOKINGS_COLLECTION = "bookings"
        const val USERS_COLLECTION = "users"
    }

    private val bookingsRef get() = firestore.collection(BOOKINGS_COLLECTION)

    /** متابعة لحظية لحجوزات ملاعب المالك (ownerId = uid الحالي) فقط. */
    fun observeOwnerBookings(ownerId: String): Flow<List<Booking>> =
        bookingsRef.whereEqualTo("ownerId", ownerId)
            .asFlow()
            .map { snapshot -> snapshot.documents.mapNotNull { it.toObject(Booking::class.java) } }

    /** بحث بكود الحجز، مع التأكد أن الحجز يخص ownerId الحالي قبل إرجاعه. */
    suspend fun findByBookingCode(ownerId: String, code: String): Booking? {
        val snapshot = bookingsRef
            .whereEqualTo("ownerId", ownerId)
            .whereEqualTo("bookingCode", code)
            .limit(1)
            .get()
            .await()
        return snapshot.documents.firstOrNull()?.toObject(Booking::class.java)
    }

    /**
     * يؤكد الدفع فقط عبر paymentConfirmed، ولا يغيّر status إلى completed تلقائيًا
     * (التزامًا بالمواصفات: تأكيد الدفع لا يعني انتهاء الحجز).
     */
    suspend fun confirmPayment(bookingId: String) {
        bookingsRef.document(bookingId).update(
            mapOf(
                "paymentConfirmed" to true,
                "updatedAt" to System.currentTimeMillis()
            )
        ).await()
    }

    /** يحدّث حالة الحجز إلى أحد القيم المعتمدة في [BookingStatus] فقط. */
    suspend fun updateBookingStatus(bookingId: String, status: String) {
        require(
            status in setOf(
                BookingStatus.CONFIRMED,
                BookingStatus.COMPLETED,
                BookingStatus.NO_SHOW,
                BookingStatus.DISPUTED,
                BookingStatus.CANCELLED
            )
        ) { "قيمة status غير معتمدة: $status" }
        bookingsRef.document(bookingId).update(
            mapOf(
                "status" to status,
                "updatedAt" to System.currentTimeMillis()
            )
        ).await()
    }

    /**
     * يسجّل عدم حضور اللاعب: يحدّث status إلى no_show، ويزيد noShowCount لدى اللاعب
     * ضمن Transaction واحدة لضمان عدم تعارض القراءة/الكتابة (آمن من Race Conditions).
     * لا يُسمح بتمرير noShowCount من الخارج؛ الزيادة تتم هنا فقط بقيمة +1.
     */
    suspend fun markNoShow(bookingId: String, playerId: String) {
        val bookingDocRef = bookingsRef.document(bookingId)
        val userDocRef = firestore.collection(USERS_COLLECTION).document(playerId)

        firestore.runTransaction { transaction ->
            val bookingSnapshot = transaction.get(bookingDocRef)
            val booking = bookingSnapshot.toObject(Booking::class.java)
                ?: throw IllegalStateException("الحجز غير موجود")

            // حماية إضافية: لا تسجّل no_show على حجز ملغي أو مكتمل أو متنازع عليه بالفعل.
            require(booking.status == BookingStatus.CONFIRMED) {
                "لا يمكن تسجيل عدم الحضور على حجز بحالة ${booking.status}"
            }

            transaction.update(
                bookingDocRef,
                mapOf(
                    "status" to BookingStatus.NO_SHOW,
                    "updatedAt" to System.currentTimeMillis()
                )
            )

            val userSnapshot = transaction.get(userDocRef)
            val currentCount = userSnapshot.toObject(User::class.java)?.noShowCount ?: 0
            transaction.update(userDocRef, "noShowCount", currentCount + 1)
        }.await()
    }

    /**
     * يسجّل حضور اللاعب (playerArrived = true) دون تغيير status.
     * إضافة جديدة داخل مسؤولية Owner Repositories — لا تعدّل عقد Booking، فقط تحدّث
     * حقل موجود مسبقًا (playerArrived) لم تكن هناك دالة لتحديثه قبل ذلك.
     */
    suspend fun markPlayerArrived(bookingId: String) {
        bookingsRef.document(bookingId).update(
            mapOf(
                "playerArrived" to true,
                "updatedAt" to System.currentTimeMillis()
            )
        ).await()
    }

    /** يسجّل اعتراض اللاعب: يحوّل الحجز إلى disputed مع سبب الاعتراض. */
    suspend fun fileDispute(bookingId: String, reason: String) {
        bookingsRef.document(bookingId).update(
            mapOf(
                "status" to BookingStatus.DISPUTED,
                "disputeReason" to reason,
                "updatedAt" to System.currentTimeMillis()
            )
        ).await()
    }

    /**
     * يحل النزاع بتحويل الحجز إلى status نهائية (completed أو no_show أو cancelled)
     * من طرف الجهة المخولة فقط (التحقق من الصلاحية الفعلي يجب أن يكون في Firestore Rules).
     */
    suspend fun resolveDispute(bookingId: String, finalStatus: String, resolutionNote: String) {
        require(
            finalStatus in setOf(
                BookingStatus.COMPLETED,
                BookingStatus.NO_SHOW,
                BookingStatus.CANCELLED
            )
        ) { "قيمة finalStatus غير مسموحة لحل النزاع: $finalStatus" }
        bookingsRef.document(bookingId).update(
            mapOf(
                "status" to finalStatus,
                "disputeResolution" to resolutionNote,
                "updatedAt" to System.currentTimeMillis()
            )
        ).await()
    }
}

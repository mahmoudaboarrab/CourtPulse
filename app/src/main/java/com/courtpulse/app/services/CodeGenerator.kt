package com.courtpulse.app.services

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * توليد كود حجز فريد مكون من 6 أحرف، بدون أحرف ملتبسة (O, 0, I, 1).
 * يستخدمها أبو عرب في Player Booking Success عبر [generateUniqueBookingCode] فقط —
 * بدون الحاجة لمعرفة أي تفصيل داخلي (Transaction / Retry).
 *
 * Collection: booking_codes — Document ID = الكود نفسه، لضمان التفرد عبر Firestore مباشرة.
 */
@Singleton
class CodeGenerator @Inject constructor(
    private val firestore: FirebaseFirestore
) {

    private companion object {
        // تم استبعاد: O, 0, I, 1 لمنع الالتباس البصري بين الحروف والأرقام.
        const val ALLOWED_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        const val CODE_LENGTH = 6
        const val MAX_RETRIES = 5
        const val CODES_COLLECTION = "booking_codes"
    }

    /**
     * API عامة لأبو عرب: يولّد كودًا فريدًا ويربطه بـ [bookingId] داخل booking_codes.
     * يرمي استثناء بعد استهلاك كل المحاولات (تعارض متكرر أو خطأ شبكة).
     *
     * @return الكود المولَّد (6 أحرف).
     */
    suspend fun generateUniqueBookingCode(bookingId: String): String {
        var lastError: Exception? = null
        repeat(MAX_RETRIES) {
            val candidate = randomCode()
            try {
                val reserved = tryReserveCode(candidate, bookingId)
                if (reserved) return candidate
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw IllegalStateException(
            "CodeGenerator: فشل توليد كود فريد بعد $MAX_RETRIES محاولات",
            lastError
        )
    }

    private fun randomCode(): String =
        (1..CODE_LENGTH).map { ALLOWED_CHARS.random() }.joinToString("")

    /**
     * يحاول حجز الكود ذريًا (Transaction): يقرأ الـ Document، ولو غير موجود ينشئه.
     * لو موجود بالفعل (تعارض)، يرجع false ليتم تجربة كود آخر في [generateUniqueBookingCode].
     */
    private suspend fun tryReserveCode(code: String, bookingId: String): Boolean {
        val docRef = firestore.collection(CODES_COLLECTION).document(code)
        return firestore.runTransaction { transaction ->
            val snapshot = transaction.get(docRef)
            if (snapshot.exists()) {
                false
            } else {
                transaction.set(
                    docRef,
                    mapOf(
                        "code" to code,
                        "bookingId" to bookingId,
                        "createdAt" to System.currentTimeMillis()
                    )
                )
                true
            }
        }.await()
    }
}

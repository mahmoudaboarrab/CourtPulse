package com.courtpulse.app.data.model

/**
 * بيانات كود الحجز — Collection: booking_codes
 * Document ID = الكود نفسه (6 أحرف)، لضمان التفرد عبر Firestore مباشرة (atomic create عبر Transaction).
 */
data class BookingCode(
    val code: String = "",
    val bookingId: String = "",
    val createdAt: Long = 0L
)

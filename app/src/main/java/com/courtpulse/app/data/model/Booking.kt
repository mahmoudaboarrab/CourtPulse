package com.courtpulse.app.data.model

/**
 * بيانات الحجز — Collection: bookings
 * Shared Model بين Owner Module و Player Module. أي تعديل في العقد يحتاج اتفاق الفريق.
 */
data class Booking(
    val id: String = "",
    val fieldId: String = "",
    val ownerId: String = "",
    val playerId: String = "",
    val playerName: String = "",
    val date: String = "",        // yyyy-MM-dd
    val startTime: String = "",   // HH:mm
    val endTime: String = "",     // HH:mm
    val slotId: String = "",      // {fieldId}_{date}_{startTime}
    val bookingCode: String = "",
    val amount: Double = 0.0,
    val paymentConfirmed: Boolean = false,

    // القيم المعتمدة: confirmed | completed | no_show | disputed | cancelled
    val status: String = BookingStatus.CONFIRMED,

    val disputeReason: String? = null,
    val disputeResolution: String? = null,

    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

/** قيم حالة الحجز المعتمدة بالمواصفات — لا تُضاف أو تُغيَّر دون اتفاق الفريق. */
object BookingStatus {
    const val CONFIRMED = "confirmed"
    const val COMPLETED = "completed"
    const val NO_SHOW = "no_show"
    const val DISPUTED = "disputed"
    const val CANCELLED = "cancelled"
}

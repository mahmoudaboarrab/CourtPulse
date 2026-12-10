package com.courtpulse.app.data.model

/**
 * بيانات الحجز — Shared Model بين Owner / Player / Admin، وبنفس الأسماء في REST API.
 * الحجز الواحد ممكن يغطي ساعة أو أكتر متتالية (slotIds)، والسعر = pricePerHour × عدد الساعات.
 */
data class Booking(
    val id: String = "",
    val fieldId: String = "",
    val fieldName: String = "",
    val ownerId: String = "",
    val playerId: String = "",
    val playerName: String = "",
    val date: String = "",        // yyyy-MM-dd (Africa/Cairo)
    val startTime: String = "",   // HH:mm
    val endTime: String = "",     // HH:mm أو 24:00
    val slotId: String = "",      // أول slot: {fieldId}_{date}_{startTime}
    val slotIds: List<String> = emptyList(),
    val bookingCode: String = "",
    val amount: Double = 0.0,
    val paymentConfirmed: Boolean = false,
    val playerArrived: Boolean = false,

    // القيم المعتمدة: confirmed | completed | no_show | disputed | cancelled
    val status: String = BookingStatus.CONFIRMED,

    val disputeReason: String? = null,
    // الحالة اللي كان عليها الحجز لحظة فتح النزاع (عشان الأدمن يرجّعها لو حكم لصالح المالك).
    val disputeFromStatus: String? = null,
    // != null يعني النزاع اتحل.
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

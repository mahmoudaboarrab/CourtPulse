package com.courtpulse.app.data.model

/**
 * بيانات الموعد — Collection: slots
 * Shared Model بين Owner Module و Player Module. أي تعديل في العقد يحتاج اتفاق الفريق.
 *
 * صيغة Document ID المعتمدة: {fieldId}_{date}_{startTime}
 * date بصيغة yyyy-MM-dd و startTime بصيغة HH:mm
 */
data class Slot(
    val id: String = "",
    val fieldId: String = "",
    val date: String = "",       // yyyy-MM-dd
    val startTime: String = "",  // HH:mm
    val endTime: String = "",    // HH:mm

    // القيم المعتمدة: open | booked | closed
    val status: String = SlotStatus.OPEN,

    val bookingId: String? = null,

    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

/** قيم حالة الـ Slot المعتمدة — لا تُضاف أو تُغيَّر دون اتفاق الفريق. */
object SlotStatus {
    const val OPEN = "open"
    const val BOOKED = "booked"
    const val CLOSED = "closed"
}

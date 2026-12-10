package com.courtpulse.app.player.model

/**
 * نماذج عرض (UI Models) خاصة بـ Player Module فقط.
 * بتتعمل من Shared Models (Field / Slot / Booking / User) جوه PlayerViewModel.
 */
data class PlayerFieldUi(
    val id: String,
    val name: String,
    val area: String,
    val address: String,
    val format: String,
    val surfaceType: String,
    val rating: Double,
    val reviewsCount: Int,
    val pricePerHour: Int,
    val amenities: List<String>,
    val photosCount: Int,
    val isAvailableNow: Boolean,
    val description: String = "",
    val isFavorite: Boolean = false,
    /** روابط صور الملعب؛ لو فاضية أو التحميل فشل بيظهر FieldImagePlaceholder. */
    val imageUrls: List<String> = emptyList()
)

data class PlayerDayUi(
    val id: String,          // yyyy-MM-dd
    val dayName: String,
    val dayNumber: String,
    val monthName: String
)

data class PlayerSlotUi(
    val id: String,
    val startTime: String,   // HH:mm
    val endTime: String,     // HH:mm
    val isAvailable: Boolean
)

enum class PlayerBookingStatus(val label: String) {
    Upcoming("حجز نشط"),
    Completed("مكتمل"),
    NoShow("No-show"),
    Disputed("اعتراض قيد المراجعة"),
    Cancelled("ملغي")
}

data class PlayerBookingUi(
    val id: String,
    val fieldId: String,
    val fieldName: String,
    val area: String,
    val dateLabel: String,
    val timeRange: String,
    val bookingCode: String,
    val amount: Int,
    val status: PlayerBookingStatus,
    val playerArrived: Boolean = false,
    val isRated: Boolean = false,
    /** confirmed ولسه مابدأش. */
    val canCancel: Boolean = false,
    /** no_show / completed / confirmed بدأ — ومفيش نزاع قبل كده. */
    val canDispute: Boolean = false,
    /** ميعاد الحجز بدأ (أو خلص). */
    val isPast: Boolean = false,
    /** قرار الأدمن لو النزاع اتحل. */
    val disputeResolution: String? = null
)

data class PlayerProfileUi(
    val name: String,
    val email: String,
    val phone: String,
    val noShowCount: Int,
    /** صورة البروفايل؛ لو null أو فشلت بيظهر أول حرف من الاسم. */
    val avatarUrl: String? = null
)

fun formatEgp(amount: Int): String = "$amount ج.م"

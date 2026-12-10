package com.courtpulse.app.data.model

/*
 * الموديلات المشتركة — نفس أسماء الحقول (camelCase) هي اللي الـ REST API (Laravel) بيرجعها/بيستقبلها.
 * كل الحقول ليها قيم افتراضية عشان Gson يقدر يقرا أي JSON ناقص.
 */

object UserRole {
    const val PLAYER = "player"
    const val OWNER = "owner"
    const val ADMIN = "admin"
}

object AccountType {
    const val PLAYER = "player"
    const val OWNER = "owner"
}

/**
 * كل حساب جديد = player. دور owner بيتضاف بس لما الأدمن يوافق على طلب "سجل ملعبك".
 * نفس الحساب ممكن يبقى لاعب + مالك.
 */
data class User(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val roles: List<String> = listOf(UserRole.PLAYER),
    val fcmToken: String? = null,
    /** عدد إبلاغات الـ No-show الفعالة (الإبلاغ اللي اتقبل اعتراضه مش بيتحسب). */
    val noShowCount: Int = 0,
    /** بيتحظر عند 3 إبلاغات. */
    val isBanned: Boolean = false,
    /** اختار نوع الحساب أول مرة (لاعب / صاحب ملعب). */
    val accountTypeChosen: Boolean = false,
    /** اختياره أول مرة — صاحب ملعب = بيتوجّه لفورم "سجل ملعبك" بس الدور مايتضافش غير بموافقة الأدمن. */
    val accountType: String = AccountType.PLAYER,
    val termsAccepted: Boolean = false,
    val favoriteFieldIds: List<String> = emptyList(),
    val createdAt: Long = 0L
) {
    val isOwner: Boolean get() = UserRole.OWNER in roles
    val isAdmin: Boolean get() = UserRole.ADMIN in roles
}

object Amenity {
    const val LIGHTS = "lights"
    const val SHOWER = "shower"
    const val PARKING = "parking"
    const val CAFETERIA = "cafeteria"
    val ALL = listOf(LIGHTS, SHOWER, PARKING, CAFETERIA)
}

object FieldStatus {
    const val PENDING = "pending"
    const val APPROVED = "approved"
    const val REJECTED = "rejected"
}

const val DEFAULT_CANCELLATION_POLICY_AR = "إلغاء مجاني حتى 4 ساعات قبل الموعد، بعد كده = No-show"
const val DEFAULT_CANCELLATION_POLICY_EN = "Free cancellation up to 4 hours before the slot; after that = No-show"

/** الملعب. طلب "سجل ملعبك" = ملعب بحالة pending لحد ما الأدمن يوافق. */
data class Field(
    val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val name: String = "",
    val address: String = "",
    val area: String = "",
    /** رقم تليفون للتواصل. */
    val phone: String = "",
    val description: String = "",
    val surfaceType: String = "",
    val format: String = "",
    val lat: Double? = null,
    val lng: Double? = null,
    /** اللينك اللي المالك حطه (Google Maps). */
    val mapsUrl: String = "",
    val workingHoursStart: String = "16:00",
    val workingHoursEnd: String = "24:00",
    val pricePerHour: Double = 0.0,
    val images: List<String> = emptyList(),
    /** مفاتيح من [Amenity]. */
    val amenities: List<String> = emptyList(),
    val cancellationPolicy: String = DEFAULT_CANCELLATION_POLICY_AR,
    val rating: Double = 0.0,
    val reviewsCount: Int = 0,
    val status: String = FieldStatus.PENDING,
    val rejectionReason: String? = null,
    /** محسوبة من السيرفر في GET /courts: فيه موعد فاضي في الساعة الحالية أو اللي بعدها. */
    val availableNow: Boolean = false,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    /** https://maps.google.com/?q={lat},{lng} — Deep Link من غير API. */
    fun googleMapsLink(): String = when {
        lat != null && lng != null -> "https://maps.google.com/?q=$lat,$lng"
        mapsUrl.isNotBlank() -> mapsUrl
        else -> "https://maps.google.com/?q=" + android.net.Uri.encode("$name $address")
    }
}

object SlotStatus {
    const val OPEN = "open"
    const val BOOKED = "booked"
    const val CLOSED = "closed"
}

/** موعد ساعة. id = {fieldId}_{date}_{startTime} — ومفتاح (fieldId, date, startTime) Unique في الـ DB. */
data class Slot(
    val id: String = "",
    val fieldId: String = "",
    val date: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val status: String = SlotStatus.OPEN,
    val bookingId: String? = null,
    val updatedAt: Long = 0L
)

object BookingStatus {
    const val CONFIRMED = "confirmed"   // اتحجز ولسه
    const val ATTENDED = "attended"     // المالك أكّد الحضور واستلام الكاش = "تم"
    const val NO_SHOW = "no_show"
    const val CANCELLED = "cancelled"
}

data class Booking(
    val id: String = "",
    val fieldId: String = "",
    val fieldName: String = "",
    val fieldAddress: String = "",
    val fieldMapsLink: String = "",
    val ownerId: String = "",
    val playerId: String = "",
    val playerName: String = "",
    val playerPhone: String = "",
    val date: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val slotIds: List<String> = emptyList(),
    /** 6 أرقام، Unique، مربوط بالحجز ده بس. */
    val bookingCode: String = "",
    val amount: Double = 0.0,
    val status: String = BookingStatus.CONFIRMED,
    val paymentConfirmed: Boolean = false,
    /** اللاعب ضغط "أنا موجود". */
    val playerArrived: Boolean = false,
    val arrivedAt: Long? = null,
    val rating: Int? = null,
    val ratingComment: String? = null,
    val noShowReportId: String? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

object NoShowStatus {
    const val ACTIVE = "active"         // اتسجل ومحسوب
    const val OBJECTED = "objected"     // اللاعب اعترض ومستني رد المالك (لسه محسوب)
    const val CANCELLED = "cancelled"   // المالك قبل الاعتراض → الإبلاغ اتلغى
    const val UPHELD = "upheld"         // المالك رفض الاعتراض
}

/** لوج الإبلاغ: التاريخ + السبب + الاعتراض + رد المالك. */
data class NoShowReport(
    val id: String = "",
    val bookingId: String = "",
    val bookingCode: String = "",
    val fieldId: String = "",
    val fieldName: String = "",
    val ownerId: String = "",
    val playerId: String = "",
    val playerName: String = "",
    val date: String = "",
    val startTime: String = "",
    val reason: String = "",
    val reportedAt: Long = 0L,
    /** رقم التحذير وقت الإبلاغ (1/3، 2/3، 3/3). */
    val warningNumber: Int = 1,
    val objection: String? = null,
    val objectedAt: Long? = null,
    val ownerReply: String? = null,
    val decidedAt: Long? = null,
    val status: String = NoShowStatus.ACTIVE
)

const val NO_SHOW_BAN_LIMIT = 3

package com.courtpulse.app.domain

import com.courtpulse.app.core.AppLanguage
import com.courtpulse.app.core.TimeUtils
import java.time.LocalDate

enum class Area {
    NEW_CAIRO, NASR_CITY, MAADI, ZAMALEK, GIZA, OCTOBER, ALEXANDRIA, TANTA;

    companion object {
        private val keywords = mapOf(
            TANTA to listOf("طنطا", "tanta", "الغربية"),
            ALEXANDRIA to listOf("إسكندرية", "اسكندرية", "الإسكندرية", "alex", "سموحة", "ستانلي"),
            OCTOBER to listOf("أكتوبر", "اكتوبر", "october", "زايد", "zayed"),
            GIZA to listOf("الجيزة", "جيزة", "giza", "الهرم", "فيصل"),
            ZAMALEK to listOf("الزمالك", "zamalek"),
            MAADI to listOf("المعادي", "maadi"),
            NASR_CITY to listOf("مدينة نصر", "nasr"),
            NEW_CAIRO to listOf("التجمع", "القاهرة الجديدة", "new cairo", "settlement"),
        )

        fun guess(text: String): Area {
            val t = text.lowercase()
            return keywords.entries.firstOrNull { (_, words) -> words.any { t.contains(it) } }?.key ?: NEW_CAIRO
        }
    }
}

enum class Surface { ARTIFICIAL, NATURAL, TARTAN }

enum class BookingStatus { CONFIRMED, ATTENDED, CANCELLED, NO_SHOW }

enum class ReportStatus { ACTIVE, OBJECTION_PENDING, OBJECTION_REJECTED, CANCELLED }

enum class ApplicationStatus { PENDING, APPROVED, REJECTED }

enum class SlotState { AVAILABLE, BOOKED, CLOSED, PAST }

data class User(
    val id: String,
    val name: String,
    val email: String,
    val phone: String?,
    val isOwner: Boolean,
    val isAdmin: Boolean,
    val bannedUntil: Long?,
) {
    fun isBanned(now: Long) = bannedUntil != null && bannedUntil > now
}

data class Court(
    val id: Long,
    val ownerId: String?,
    val name: String,
    val nameEn: String,
    val area: Area,
    val address: String,
    val addressEn: String,
    val lat: Double,
    val lng: Double,
    val phone: String,
    val surface: Surface,
    val format: Int,
    val pricePerHour: Int,
    val openHour: Int,
    val closeHour: Int,
    val hasLight: Boolean,
    val hasShower: Boolean,
    val hasParking: Boolean,
    val hasCafeteria: Boolean,
    val photos: List<String>,
    val ratingSum: Int,
    val ratingCount: Int,
    val cancellationPolicy: String?,
    val workingHoursText: String?,
) {
    val rating: Double get() = if (ratingCount == 0) 0.0 else ratingSum.toDouble() / ratingCount
    val ratingLabel: String get() = if (ratingCount == 0) "–" else String.format(java.util.Locale.US, "%.1f", rating)
    fun displayName(lang: AppLanguage) = if (lang == AppLanguage.EN && nameEn.isNotBlank()) nameEn else name
    fun displayAddress(lang: AppLanguage) = if (lang == AppLanguage.EN && addressEn.isNotBlank()) addressEn else address
    /** Bookable slot ids of a day, e.g. 16..25 for 16:00 → 02:00. */
    val slotIds: IntRange get() = openHour until (if (closeHour <= openHour) closeHour + 24 else closeHour)
}

data class Rating(val id: Long, val bookingId: Long, val stars: Int, val comment: String?, val createdAt: Long)

data class NoShowReport(
    val id: Long,
    val bookingId: Long,
    val courtId: Long,
    val playerId: String,
    val note: String?,
    val createdAt: Long,
    val status: ReportStatus,
    val strikeNumber: Int,
    val objectionNote: String?,
    val objectionAt: Long?,
    val repliedAt: Long?,
)

data class Booking(
    val id: Long,
    val code: String,
    val court: Court,
    val playerId: String,
    val playerName: String,
    val date: LocalDate,
    val slotId: Int,
    val startAt: Long,
    val price: Int,
    val status: BookingStatus,
    val arrivedAt: Long?,
    val confirmedAt: Long?,
    val report: NoShowReport?,
    val rating: Rating?,
) {
    val endAt: Long get() = startAt + TimeUtils.HOUR_MS
    val timeRange: String get() = TimeUtils.slotRange(slotId)
    fun isUpcoming(now: Long) = status == BookingStatus.CONFIRMED && endAt > now
    fun canCancelFree(now: Long) = startAt - now >= TimeUtils.FREE_CANCEL_WINDOW_MS
    fun canReportNoShow(now: Long) = status == BookingStatus.CONFIRMED && now >= startAt + TimeUtils.NO_SHOW_AFTER_MS
    fun canRate() = status == BookingStatus.ATTENDED && rating == null
}

data class Slot(
    val courtId: Long,
    val date: LocalDate,
    val slotId: Int,
    val startAt: Long,
    val state: SlotState,
    val bookingCode: String?,
    val manuallyClosed: Boolean,
) {
    val label: String get() = TimeUtils.hourLabel(slotId)
    val range: String get() = TimeUtils.slotRange(slotId)
}

data class OwnerStats(
    val total: Int,
    val attended: Int,
    val cancelled: Int,
    val noShow: Int,
    val pendingObjections: Int,
)

data class OwnerApplication(
    val id: Long,
    val userId: String,
    val applicantName: String,
    val courtName: String,
    val address: String,
    val mapsLink: String,
    val phone: String,
    val surface: Surface,
    val pricePerHour: Int,
    val workingHours: String,
    val hasLight: Boolean,
    val hasShower: Boolean,
    val hasParking: Boolean,
    val hasCafeteria: Boolean,
    val photos: List<String>,
    val status: ApplicationStatus,
    val rejectReason: String?,
    val createdAt: Long,
) {
    val requestNumber: String get() = "#REQ-" + (4091 + id)
}

data class ApplicationForm(
    val courtName: String,
    val address: String,
    val mapsLink: String,
    val phone: String,
    val surface: Surface,
    val pricePerHour: Int,
    val workingHours: String,
    val hasLight: Boolean,
    val hasShower: Boolean,
    val hasParking: Boolean,
    val hasCafeteria: Boolean,
    val photos: List<String>,
)

data class CourtEdit(
    val name: String,
    val mapsLink: String,
    val phone: String,
    val surface: Surface,
    val pricePerHour: Int,
    val hasLight: Boolean,
    val hasShower: Boolean,
    val hasParking: Boolean,
    val hasCafeteria: Boolean,
    val workingHoursText: String,
    val cancellationPolicy: String,
    val photos: List<String>,
)

data class LogEntry(val type: String, val details: String?, val at: Long)

data class GoogleAccount(val name: String, val email: String)

enum class CancelOutcome { FREE, LATE_COUNTED_AS_NO_SHOW }

/** Parses "https://maps.google.com/?q=30.78,31.00" or "30.78,31.00". */
fun parseLatLng(text: String): Pair<Double, Double>? {
    val m = Regex("(-?\\d{1,2}\\.\\d+)\\s*,\\s*(-?\\d{1,3}\\.\\d+)").find(text) ?: return null
    return m.groupValues[1].toDouble() to m.groupValues[2].toDouble()
}

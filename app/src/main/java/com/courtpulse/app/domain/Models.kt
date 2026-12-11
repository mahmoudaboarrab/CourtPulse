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
    val emailVerified: Boolean = true,
    val avatarUri: String? = null,
    /** false right after the first sign-in: AppRoot shows the optional profile-photo step. */
    val avatarPromptDone: Boolean = true,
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
) {
    /** Strike created by the player's own late cancellation (not an owner report) -> no objection. */
    val isLateCancellation: Boolean get() = note == LATE_CANCEL_NOTE

    companion object {
        const val LATE_CANCEL_NOTE = "late_cancellation"
    }
}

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
    fun canReportNoShow(now: Long) = status == BookingStatus.CONFIRMED && TimeUtils.canReportNoShowAt(startAt, now)
    /** When the owner may report this booking as a no-show (10 min after the start). */
    val noShowReportOpensAt: Long get() = TimeUtils.noShowReportOpensAt(startAt)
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

/** The court phone is not part of the form: the repository takes the applicant's account phone. */
data class ApplicationForm(
    val courtName: String,
    val address: String,
    val mapsLink: String,
    val surface: Surface,
    val pricePerHour: Int,
    val workingHours: String,
    val hasLight: Boolean,
    val hasShower: Boolean,
    val hasParking: Boolean,
    val hasCafeteria: Boolean,
    val photos: List<String>,
)

/** No phone (always the owner's account phone) and no cancellation policy (app-wide default). */
data class CourtEdit(
    val name: String,
    val mapsLink: String,
    val surface: Surface,
    val pricePerHour: Int,
    val hasLight: Boolean,
    val hasShower: Boolean,
    val hasParking: Boolean,
    val hasCafeteria: Boolean,
    /** Slot ids: close > 24 means after midnight (16 -> 26 = 16:00 - 02:00). */
    val openHour: Int,
    val closeHour: Int,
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

// ───────────────────────────── Form validation ─────────────────────────────

private val GOOGLE_MAPS_LINK = Regex(
    "^(?:https?://)?(?:" +
        "(?:www\\.)?google\\.(?:com|com\\.eg|eg)/maps[/?]\\S+" +
        "|maps\\.google\\.(?:com|com\\.eg|eg)/\\S+" +
        "|maps\\.app\\.goo\\.gl/\\S+" +
        "|goo\\.gl/maps/\\S+" +
        ")$",
    RegexOption.IGNORE_CASE,
)

/** True only for Google Maps links: google.com/maps/…, maps.google.com/?q=…, maps.app.goo.gl/…, goo.gl/maps/… */
fun isGoogleMapsLink(text: String): Boolean = GOOGLE_MAPS_LINK.matches(text.trim())

private val EGYPT_MOBILE = Regex("^(?:\\+20|0020|20)?0?(1[0125]\\d{8})$")

/**
 * Egyptian mobile number (010 Vodafone, 011 Etisalat, 012 Orange, 015 WE) in canonical "01XXXXXXXXX" form.
 * Accepts +20 / 0020 / 20 prefixes, spaces and dashes. Null when it isn't a valid Egyptian mobile.
 */
fun normalizeEgyptianMobile(text: String): String? {
    val compact = text.trim().replace(Regex("[\\s-]"), "")
    val m = EGYPT_MOBILE.find(compact) ?: return null
    return "0" + m.groupValues[1]
}

/** Latest closing slot id for an opening hour: at most 24h and no later than 06:00 the next day. */
fun maxCloseHour(openHour: Int): Int = minOf(openHour + 24, 30)

/** "16:00 - 02:00" – the canonical text the application stores (understood by parseWorkingHours). */
fun workingHoursText(openHour: Int, closeHour: Int): String =
    TimeUtils.hourLabel(openHour) + " - " + TimeUtils.hourLabel(closeHour)

/** Live owner search: any part of the 6-digit code matches ("45" matches 104512). An empty query matches nothing. */
fun matchesBookingCode(code: String, query: String): Boolean = query.isNotEmpty() && code.contains(query)

package com.courtpulse.app.domain

import com.courtpulse.app.core.AppLanguage
import java.time.LocalDate
import java.time.LocalTime

/*
 * Domain models. Everything here comes from the backend (ids are the server ids).
 * Money is in whole EGP: the data layer converts from/to the server's piasters.
 * Removed on purpose (the backend has no route for them): ratings, favorites, avatars, booking codes,
 * "I'm here", no-show reports/objections, manual slot closing, court surface/format/amenities/phone.
 */

// ───────────────────────────── Areas ─────────────────────────────

/**
 * The backend has no "list areas" route: [all] mirrors CitiesAreasSeeder (ids are assigned in this order
 * on a freshly seeded database). Court responses also carry their own area (id, name, city).
 */
data class Area(val id: Long, val name: String, val city: String) {
    companion object {
        val all: List<Area> = listOf(
            Area(1, "مدينة نصر", "القاهرة"),
            Area(2, "المعادي", "القاهرة"),
            Area(3, "التجمع الخامس", "القاهرة"),
            Area(4, "مصر الجديدة", "القاهرة"),
            Area(5, "الدقي", "الجيزة"),
            Area(6, "الهرم", "الجيزة"),
            Area(7, "الشيخ زايد", "الجيزة"),
            Area(8, "6 أكتوبر", "الجيزة"),
            Area(9, "المنصورة", "الدقهلية"),
            Area(10, "ميت غمر", "الدقهلية"),
            Area(11, "السنبلاوين", "الدقهلية"),
            Area(12, "طلخا", "الدقهلية"),
        )

        fun byId(id: Long?): Area? = all.firstOrNull { it.id == id }
    }
}

// ───────────────────────────── Users ─────────────────────────────

/** Fixed at sign-up; each role only reaches its own routes. */
enum class UserRole { PLAYER, OWNER }

data class User(
    val id: Long,
    val name: String,
    val phone: String,
    val role: UserRole,
) {
    val isOwner: Boolean get() = role == UserRole.OWNER
}

// ───────────────────────────── Courts ─────────────────────────────

data class CourtPhoto(
    val id: Long,
    val url: String,
    val thumbnailUrl: String?,
    val isCover: Boolean,
)

/** Same opening and closing hour for the 7 days (the app sends one range to every day). */
data class OpeningHours(val openHour: Int, val closeHour: Int)

data class Court(
    val id: Long,
    val name: String,
    val description: String?,
    val area: Area,
    val address: String,
    val lat: Double?,
    val lng: Double?,
    /** The owner's phone. Null until the backend returns it in the court payload. */
    val phone: String?,
    /** EGP per hour. */
    val pricePerHour: Int,
    /** Only present when the court was loaded with its working hours (details / owner screens). */
    val hours: OpeningHours?,
    val photos: List<CourtPhoto>,
    val coverUrl: String?,
    val isActive: Boolean = true,
) {
    // The backend stores a single name/address: kept so the screens don't branch on language.
    fun displayName(@Suppress("UNUSED_PARAMETER") lang: AppLanguage) = name
    fun displayAddress(@Suppress("UNUSED_PARAMETER") lang: AppLanguage) = address
}

// ───────────────────────────── Slots ─────────────────────────────

data class Slot(
    val courtId: Long,
    val date: LocalDate,
    val start: LocalTime,
    val end: LocalTime,
    /** EGP. */
    val price: Int,
    /** False when already booked or already in the past (the server does not tell which). */
    val available: Boolean,
) {
    val label: String get() = start.hhmm()
    val range: String get() = start.hhmm() + " – " + end.hhmm()
}

// ───────────────────────────── Bookings ─────────────────────────────

/** Server statuses: pending (unpaid, expires), confirmed, completed, cancelled, expired. */
enum class BookingStatus {
    PENDING, CONFIRMED, COMPLETED, CANCELLED, EXPIRED;

    /** Still holds the slot. */
    val isActive: Boolean get() = this == PENDING || this == CONFIRMED
}

/** The slim court info that comes inside a booking. */
data class BookingCourt(
    val id: Long,
    val name: String,
    val address: String?,
    val coverUrl: String?,
)

data class Booking(
    val id: Long,
    val court: BookingCourt,
    /** Only set on the owner's list. */
    val playerId: Long?,
    val playerName: String?,
    val playerPhone: String?,
    val date: LocalDate,
    val start: LocalTime,
    val end: LocalTime,
    /** Epoch ms of [start] / [end] in the Cairo time zone (the server's zone). */
    val startAt: Long,
    val endAt: Long,
    /** EGP. */
    val price: Int,
    val status: BookingStatus,
    /** Unpaid bookings are released at this moment (epoch ms). */
    val expiresAt: Long?,
) {
    val timeRange: String get() = start.hhmm() + " – " + end.hhmm()
    fun isUpcoming(now: Long) = status.isActive && endAt > now
    /** The server refuses to cancel once the booking has started. */
    fun canCancel(now: Long) = status.isActive && startAt > now
}

// ───────────────────────────── Owner ─────────────────────────────

data class OwnerStats(
    val total: Int,
    /** Completed bookings ("حضروا"). */
    val attended: Int,
    val cancelled: Int,
    /** Bookings still waiting for confirmation. */
    val pending: Int,
    /** "إجمالي الأرباح" in EGP: sum of the prices of COMPLETED bookings of the court ([Earnings.attendedTotal]). */
    val earnings: Int = 0,
)

/** "سجّل ملعبك" / "إضافة ملعب": the court goes live immediately. The court phone is the owner's account phone. */
data class NewCourtForm(
    val courtName: String,
    val address: String,
    val mapsLink: String,
    val areaId: Long,
    val pricePerHour: Int,
    /** Hours of the day: open 8, close 23 = 08:00 - 23:00. Close must be after open and at most 23. */
    val openHour: Int,
    val closeHour: Int,
    /** Local image Uris (as text). They are uploaded after the court is created. */
    val photos: List<String>,
)

/** Null hours = unchanged (the existing per-day hours stay untouched on the server). */
data class CourtEdit(
    val name: String,
    val mapsLink: String,
    val pricePerHour: Int,
    val openHour: Int?,
    val closeHour: Int?,
)

// ───────────────────────────── Helpers ─────────────────────────────

fun LocalTime.hhmm(): String = hour.toString().padStart(2, '0') + ":" + minute.toString().padStart(2, '0')

/** "08:00" */
fun hourText(hour: Int): String = hour.toString().padStart(2, '0') + ":00"

/** Parses "https://maps.google.com/?q=30.78,31.00" or "30.78,31.00". Short links (maps.app.goo.gl) carry no coordinates. */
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
 * Egyptian mobile number (010 Vodafone, 011 Etisalat, 012 Orange, 015 WE) in the canonical "01XXXXXXXXX" form
 * that the backend accepts (^01[0125][0-9]{8}$). Accepts +20 / 0020 / 20 prefixes, spaces and dashes.
 */
fun normalizeEgyptianMobile(text: String): String? {
    val compact = text.trim().replace(Regex("[\\s-]"), "")
    val m = EGYPT_MOBILE.find(compact) ?: return null
    return "0" + m.groupValues[1]
}

/** The backend needs close_time after open_time on the same day, so the latest closing hour is 23:00. */
const val LAST_CLOSE_HOUR = 23

fun maxCloseHour(@Suppress("UNUSED_PARAMETER") openHour: Int): Int = LAST_CLOSE_HOUR
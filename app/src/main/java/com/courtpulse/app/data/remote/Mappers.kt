package com.courtpulse.app.data.remote

import com.courtpulse.app.core.CpException
import com.courtpulse.app.core.ErrorCode
import com.courtpulse.app.core.TimeUtils
import com.courtpulse.app.domain.Area
import com.courtpulse.app.domain.Booking
import com.courtpulse.app.domain.BookingCourt
import com.courtpulse.app.domain.BookingStatus
import com.courtpulse.app.domain.Court
import com.courtpulse.app.domain.CourtPhoto
import com.courtpulse.app.domain.OpeningHours
import com.courtpulse.app.domain.Slot
import com.courtpulse.app.domain.User
import com.courtpulse.app.domain.UserRole
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import kotlin.math.roundToInt

/*
 * Server DTO → domain model. Pure functions, no I/O.
 * - Money: the server stores piasters, the app works in whole EGP.
 * - Time: the server's wall clock is Africa/Cairo (config/app.php) → TimeUtils.zone.
 */

// ───────────────────────── Money ─────────────────────────

fun piastersToEgp(piasters: Long): Int = (piasters / 100.0).roundToInt()

fun egpToPiasters(egp: Int): Long = egp * 100L

// ───────────────────────── Users ─────────────────────────

/** Only players and court owners use the app. An admin account is refused (FORBIDDEN). */
fun UserDto.toDomain(): User = User(
    id = id,
    name = name,
    phone = phone.orEmpty(),
    role = when (role) {
        ApiRoles.PLAYER -> UserRole.PLAYER
        ApiRoles.OWNER -> UserRole.OWNER
        else -> throw CpException(ErrorCode.FORBIDDEN)
    },
)

fun UserRole.toApi(): String = when (this) {
    UserRole.PLAYER -> ApiRoles.PLAYER
    UserRole.OWNER -> ApiRoles.OWNER
}

// ───────────────────────── Courts ─────────────────────────

fun PhotoDto.toDomain(): CourtPhoto = CourtPhoto(
    id = id,
    url = url,
    thumbnailUrl = thumbnailUrl,
    isCover = isCover,
)

/**
 * [phone] = the account phone, passed for the owner's own courts. Players get the court payload's phone,
 * which the backend does not return yet (null = the screen hides it).
 */
fun FieldDto.toDomain(phone: String? = null): Court {
    val photoList = photos.orEmpty().map { it.toDomain() }
    val cover = coverPhoto?.toDomain() ?: photoList.firstOrNull { it.isCover } ?: photoList.firstOrNull()
    return Court(
        id = id,
        name = name,
        description = description?.takeIf { it.isNotBlank() },
        area = area?.let { Area(it.id, it.name, it.city.orEmpty()) } ?: Area(0, "", ""),
        address = address.orEmpty(),
        lat = latitude,
        lng = longitude,
        phone = phone ?: this.phone?.takeIf { it.isNotBlank() },
        pricePerHour = piastersToEgp(pricePerHour),
        hours = workingHours?.firstOrNull()?.let {
            // Every day has the same range when the court was created by the app; a court made elsewhere shows its first day.
            OpeningHours(it.openTime.toHour(), it.closeTime.toHour())
        },
        photos = photoList,
        coverUrl = cover?.thumbnailUrl ?: cover?.url,
        isActive = status != "inactive",
    )
}

private fun String.toHour(): Int = LocalTime.parse(this).hour

// ───────────────────────── Slots ─────────────────────────

fun SlotDto.toDomain(courtId: Long, date: LocalDate): Slot = Slot(
    courtId = courtId,
    date = date,
    start = LocalTime.parse(startTime),
    end = LocalTime.parse(endTime),
    price = piastersToEgp(price),
    available = isAvailable,
)

// ───────────────────────── Bookings ─────────────────────────

fun statusFromApi(value: String): BookingStatus = when (value) {
    ApiBookingStatus.PENDING -> BookingStatus.PENDING
    ApiBookingStatus.CONFIRMED -> BookingStatus.CONFIRMED
    ApiBookingStatus.COMPLETED -> BookingStatus.COMPLETED
    ApiBookingStatus.CANCELLED -> BookingStatus.CANCELLED
    // "expired" and anything unknown release the slot, so they are treated as expired.
    else -> BookingStatus.EXPIRED
}

/**
 * [now] (epoch ms) decides whether an unpaid booking is already expired: the server only flips
 * pending → expired when its scheduler runs (not guaranteed on serverless hosting), while a pending booking
 * past `expires_at` no longer blocks the slot there.
 */
fun BookingDto.toDomain(now: Long = System.currentTimeMillis()): Booking {
    val day = LocalDate.parse(date)
    val start = LocalTime.parse(startTime)
    val end = LocalTime.parse(endTime)
    val expiry = expiresAt?.let { runCatching { OffsetDateTime.parse(it).toInstant().toEpochMilli() }.getOrNull() }
    var state = statusFromApi(status)
    if (state == BookingStatus.PENDING && expiry != null && expiry <= now) state = BookingStatus.EXPIRED
    return Booking(
        id = id,
        court = field?.let { BookingCourt(it.id, it.name, it.address, it.cover) }
            ?: BookingCourt(0, "", null, null),
        playerId = player?.id,
        playerName = player?.name,
        playerPhone = player?.phone,
        date = day,
        start = start,
        end = end,
        startAt = day.atTime(start).atZone(TimeUtils.zone).toInstant().toEpochMilli(),
        endAt = day.atTime(end).atZone(TimeUtils.zone).toInstant().toEpochMilli(),
        price = piastersToEgp(totalPrice),
        status = state,
        expiresAt = expiry,
    )
}

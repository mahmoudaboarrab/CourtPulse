package com.courtpulse.app.data

import com.courtpulse.app.data.db.BookingFull
import com.courtpulse.app.data.db.CourtEntity
import com.courtpulse.app.data.db.NoShowReportEntity
import com.courtpulse.app.data.db.OwnerApplicationEntity
import com.courtpulse.app.data.db.RatingEntity
import com.courtpulse.app.data.db.UserEntity
import com.courtpulse.app.domain.ApplicationStatus
import com.courtpulse.app.domain.Area
import com.courtpulse.app.domain.Booking
import com.courtpulse.app.domain.BookingStatus
import com.courtpulse.app.domain.Court
import com.courtpulse.app.domain.NoShowReport
import com.courtpulse.app.domain.OwnerApplication
import com.courtpulse.app.domain.Rating
import com.courtpulse.app.domain.ReportStatus
import com.courtpulse.app.domain.Surface
import com.courtpulse.app.domain.User
import java.time.LocalDate

fun UserEntity.toDomain() = User(
    id, name, email, phone, isOwner, isAdmin, bannedUntil,
    emailVerified = emailVerified, avatarUri = avatarUri, avatarPromptDone = avatarPromptDone,
)

fun String.splitPhotos(): List<String> = split('|').filter { it.isNotBlank() }

fun List<String>.joinPhotos(): String = joinToString("|")

fun CourtEntity.toDomain() = Court(
    id = id, ownerId = ownerId, name = name, nameEn = nameEn,
    area = runCatching { Area.valueOf(area) }.getOrDefault(Area.NEW_CAIRO),
    address = address, addressEn = addressEn, lat = lat, lng = lng, phone = phone,
    surface = runCatching { Surface.valueOf(surface) }.getOrDefault(Surface.ARTIFICIAL),
    format = format, pricePerHour = pricePerHour, openHour = openHour, closeHour = closeHour,
    hasLight = hasLight, hasShower = hasShower, hasParking = hasParking, hasCafeteria = hasCafeteria,
    photos = photos.splitPhotos(), ratingSum = ratingSum, ratingCount = ratingCount,
    workingHoursText = workingHoursText,
)

fun NoShowReportEntity.toDomain() = NoShowReport(
    id, bookingId, courtId, playerId, note, createdAt, ReportStatus.valueOf(status), strikeNumber,
    objectionNote, objectionAt, repliedAt,
)

fun RatingEntity.toDomain() = Rating(id, bookingId, stars, comment, createdAt)

fun BookingFull.toDomain() = Booking(
    id = booking.id,
    code = booking.code,
    court = court.toDomain(),
    playerId = booking.playerId,
    playerName = player?.name.orEmpty(),
    date = LocalDate.parse(booking.date),
    slotId = booking.slotId,
    startAt = booking.startAt,
    price = booking.price,
    status = BookingStatus.valueOf(booking.status),
    arrivedAt = booking.arrivedAt,
    confirmedAt = booking.confirmedAt,
    report = report?.toDomain(),
    rating = rating?.toDomain(),
)

fun OwnerApplicationEntity.toDomain(applicantName: String) = OwnerApplication(
    id = id, userId = userId, applicantName = applicantName, courtName = courtName, address = address,
    mapsLink = mapsLink, phone = phone,
    surface = runCatching { Surface.valueOf(surface) }.getOrDefault(Surface.ARTIFICIAL),
    pricePerHour = pricePerHour, workingHours = workingHours,
    hasLight = hasLight, hasShower = hasShower, hasParking = hasParking, hasCafeteria = hasCafeteria,
    photos = photos.splitPhotos(), status = ApplicationStatus.valueOf(status), rejectReason = rejectReason,
    createdAt = createdAt,
)

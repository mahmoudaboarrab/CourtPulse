package com.courtpulse.app.domain

import com.courtpulse.app.core.CpException
import com.courtpulse.app.core.ErrorCode

/**
 * Pure rules for an owner's courts (unit-tested). They only give instant feedback before a request is sent:
 * the backend stays the authority and answers 409 / 422 when a rule is broken.
 */
object CourtRules {
    /** The app keeps every court at 3 to 5 photos (the backend allows up to 10). */
    const val MIN_PHOTOS = 3
    const val MAX_PHOTOS = 5

    /** The backend refuses a price under 100 piasters. */
    const val MIN_PRICE_EGP = 1

    /** True when [count] photos are enough to publish a court. */
    fun isValidPhotoCount(count: Int): Boolean = count in MIN_PHOTOS..MAX_PHOTOS

    /** New photos are appended to the current ones. Errors: PHOTOS_LIMIT above [MAX_PHOTOS]. */
    fun checkAddPhotos(currentCount: Int, addedCount: Int) {
        if (currentCount + addedCount > MAX_PHOTOS) throw CpException(ErrorCode.PHOTOS_LIMIT)
    }

    /** Errors: PHOTOS_LIMIT (a court can't go below [MIN_PHOTOS]). */
    fun checkRemovePhoto(currentCount: Int) {
        if (currentCount - 1 < MIN_PHOTOS) throw CpException(ErrorCode.PHOTOS_LIMIT)
    }

    fun isValidPrice(egp: Int): Boolean = egp >= MIN_PRICE_EGP

    /** Opening hour 0..22; closing hour after it and no later than 23:00 (the server needs close_time > open_time the same day). */
    fun isValidHours(openHour: Int, closeHour: Int): Boolean =
        openHour in 0 until LAST_CLOSE_HOUR && closeHour in (openHour + 1)..LAST_CLOSE_HOUR

    /** A booking that still holds its slot and has not ended yet (upcoming or running) blocks deleting its court. */
    fun blocksDeletion(status: BookingStatus, endAt: Long, now: Long): Boolean =
        status.isActive && endAt > now

    /** [bookings] = (status, endAt) of the court's bookings. */
    fun canDelete(bookings: List<Pair<BookingStatus, Long>>, now: Long): Boolean =
        bookings.none { (status, end) -> blocksDeletion(status, end, now) }
}
package com.courtpulse.app.domain

import com.courtpulse.app.core.CpException
import com.courtpulse.app.core.ErrorCode

/**
 * Pure rules for an owner's courts (unit-tested). The Fake repository applies them today; a Remote one can
 * reuse them as a client-side pre-check while the backend stays the authority.
 */
object CourtRules {
    const val MIN_PHOTOS = 3
    const val MAX_PHOTOS = 5
    private const val SLOT_MS = 60 * 60 * 1000L

    /** A CONFIRMED booking that has not ended yet (upcoming or running) blocks deleting its court. */
    fun blocksDeletion(status: BookingStatus, startAt: Long, now: Long): Boolean =
        status == BookingStatus.CONFIRMED && startAt + SLOT_MS > now

    /** [bookings] = (status, startAt) of the court's bookings. */
    fun canDelete(bookings: List<Pair<BookingStatus, Long>>, now: Long): Boolean =
        bookings.none { (status, start) -> blocksDeletion(status, start, now) }

    /** New photos go after the current ones (the cover = first photo stays). Errors: PHOTOS_LIMIT above 5. */
    fun addPhotos(current: List<String>, added: List<String>): List<String> {
        val next = (current + added.filter { it.isNotBlank() }).distinct()
        if (next.size > MAX_PHOTOS) throw CpException(ErrorCode.PHOTOS_LIMIT)
        return next
    }

    /** Errors: NOT_FOUND (not one of the court's photos), PHOTOS_LIMIT (would go below 3). */
    fun removePhoto(current: List<String>, photo: String): List<String> {
        if (photo !in current) throw CpException(ErrorCode.NOT_FOUND)
        if (current.size - 1 < MIN_PHOTOS) throw CpException(ErrorCode.PHOTOS_LIMIT)
        return current - photo
    }

    /** The cover is the first photo. Errors: NOT_FOUND. */
    fun setCover(current: List<String>, photo: String): List<String> {
        if (photo !in current) throw CpException(ErrorCode.NOT_FOUND)
        return listOf(photo) + (current - photo)
    }
}

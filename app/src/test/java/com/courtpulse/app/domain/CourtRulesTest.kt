package com.courtpulse.app.domain

import com.courtpulse.app.core.CpException
import com.courtpulse.app.core.ErrorCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class CourtRulesTest {
    private val now = 10_000_000L
    private val hour = 60 * 60 * 1000L

    // ── Delete ──

    @Test fun upcomingBookingBlocksDeletion() {
        assertFalse(CourtRules.canDelete(listOf(BookingStatus.CONFIRMED to now + hour), now))
        assertFalse(CourtRules.canDelete(listOf(BookingStatus.PENDING to now + hour), now))
    }

    @Test fun runningBookingBlocksDeletion() {
        assertTrue(CourtRules.blocksDeletion(BookingStatus.CONFIRMED, now + hour / 2, now))
    }

    @Test fun endedBookingDoesNotBlock() {
        assertTrue(CourtRules.canDelete(listOf(BookingStatus.CONFIRMED to now), now))
    }

    @Test fun releasedOrCompletedBookingsDoNotBlock() {
        val list = listOf(
            BookingStatus.CANCELLED to now + hour,
            BookingStatus.EXPIRED to now + hour,
            BookingStatus.COMPLETED to now - hour,
        )
        assertTrue(CourtRules.canDelete(list, now))
    }

    @Test fun courtWithoutBookingsCanBeDeleted() {
        assertTrue(CourtRules.canDelete(emptyList(), now))
    }

    // ── Photos ──

    @Test fun courtNeedsThreeToFivePhotos() {
        assertFalse(CourtRules.isValidPhotoCount(2))
        assertTrue(CourtRules.isValidPhotoCount(3))
        assertTrue(CourtRules.isValidPhotoCount(5))
        assertFalse(CourtRules.isValidPhotoCount(6))
    }

    @Test fun addingAboveFivePhotosFails() {
        CourtRules.checkAddPhotos(currentCount = 3, addedCount = 2)
        val e = assertThrows(CpException::class.java) { CourtRules.checkAddPhotos(currentCount = 4, addedCount = 2) }
        assertEquals(ErrorCode.PHOTOS_LIMIT, e.code)
    }

    @Test fun removingBelowThreePhotosFails() {
        CourtRules.checkRemovePhoto(currentCount = 4)
        val e = assertThrows(CpException::class.java) { CourtRules.checkRemovePhoto(currentCount = 3) }
        assertEquals(ErrorCode.PHOTOS_LIMIT, e.code)
    }

    // ── Price and hours ──

    @Test fun priceMustBeAtLeastOnePound() {
        assertFalse(CourtRules.isValidPrice(0))
        assertTrue(CourtRules.isValidPrice(1))
    }

    @Test fun courtClosesAfterOpeningAndNoLaterThanElevenPm() {
        assertTrue(CourtRules.isValidHours(8, 23))
        assertTrue(CourtRules.isValidHours(22, 23))
        assertFalse(CourtRules.isValidHours(10, 10))
        assertFalse(CourtRules.isValidHours(23, 24))
        assertFalse(CourtRules.isValidHours(16, 2))
    }
}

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

    @Test fun upcomingConfirmedBookingBlocksDeletion() {
        assertFalse(CourtRules.canDelete(listOf(BookingStatus.CONFIRMED to now + hour), now))
    }

    @Test fun runningConfirmedBookingBlocksDeletion() {
        assertFalse(CourtRules.canDelete(listOf(BookingStatus.CONFIRMED to now - hour / 2), now))
    }

    @Test fun endedConfirmedBookingDoesNotBlock() {
        assertTrue(CourtRules.canDelete(listOf(BookingStatus.CONFIRMED to now - hour), now))
    }

    @Test fun upcomingCancelledOrSettledBookingsDoNotBlock() {
        val list = listOf(
            BookingStatus.CANCELLED to now + hour,
            BookingStatus.ATTENDED to now - 2 * hour,
            BookingStatus.NO_SHOW to now - 3 * hour,
        )
        assertTrue(CourtRules.canDelete(list, now))
    }

    @Test fun courtWithoutBookingsCanBeDeleted() {
        assertTrue(CourtRules.canDelete(emptyList(), now))
    }

    // ── Photos ──

    @Test fun addPhotosAppendsAndKeepsTheCover() {
        assertEquals(listOf("a", "b", "c", "d"), CourtRules.addPhotos(listOf("a", "b", "c"), listOf("d", "a", " ")))
    }

    @Test fun addPhotosAboveFiveFails() {
        val e = assertThrows(CpException::class.java) { CourtRules.addPhotos(listOf("a", "b", "c", "d"), listOf("e", "f")) }
        assertEquals(ErrorCode.PHOTOS_LIMIT, e.code)
    }

    @Test fun removePhotoKeepsAtLeastThree() {
        assertEquals(listOf("a", "c", "d"), CourtRules.removePhoto(listOf("a", "b", "c", "d"), "b"))
        val e = assertThrows(CpException::class.java) { CourtRules.removePhoto(listOf("a", "b", "c"), "b") }
        assertEquals(ErrorCode.PHOTOS_LIMIT, e.code)
    }

    @Test fun removeUnknownPhotoIsNotFound() {
        val e = assertThrows(CpException::class.java) { CourtRules.removePhoto(listOf("a", "b", "c", "d"), "x") }
        assertEquals(ErrorCode.NOT_FOUND, e.code)
    }

    @Test fun setCoverMovesThePhotoFirst() {
        assertEquals(listOf("c", "a", "b"), CourtRules.setCover(listOf("a", "b", "c"), "c"))
        assertEquals(listOf("a", "b", "c"), CourtRules.setCover(listOf("a", "b", "c"), "a"))
    }

    @Test fun setCoverOnUnknownPhotoIsNotFound() {
        val e = assertThrows(CpException::class.java) { CourtRules.setCover(listOf("a", "b", "c"), "x") }
        assertEquals(ErrorCode.NOT_FOUND, e.code)
    }
}

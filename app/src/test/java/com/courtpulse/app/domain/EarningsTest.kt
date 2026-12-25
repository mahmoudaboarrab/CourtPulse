package com.courtpulse.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class EarningsTest {

    private fun booking(id: Long, status: BookingStatus, price: Int) = Booking(
        id = id,
        court = BookingCourt(1, "Court", null, null),
        playerId = null,
        playerName = null,
        playerPhone = null,
        date = LocalDate.of(2026, 12, 7),
        start = LocalTime.of(20, 0),
        end = LocalTime.of(21, 0),
        startAt = 0L,
        endAt = 0L,
        price = price,
        status = status,
        expiresAt = null,
    )

    @Test fun noBookingsEarnsZero() {
        assertEquals(0, Earnings.attendedTotal(emptyList()))
    }

    @Test fun onlyCompletedBookingsCount() {
        val list = listOf(
            BookingStatus.COMPLETED to 250,
            BookingStatus.PENDING to 300,
            BookingStatus.CONFIRMED to 400,
            BookingStatus.CANCELLED to 500,
            BookingStatus.EXPIRED to 600,
        )
        assertEquals(250, Earnings.attendedTotal(list))
    }

    @Test fun usesEachBookingOwnPrice() {
        // A price change of the court does not rewrite old bookings: each booking keeps its own price.
        val list = listOf(BookingStatus.COMPLETED to 200, BookingStatus.COMPLETED to 350)
        assertEquals(550, Earnings.attendedTotal(list))
    }

    @Test fun negativePriceCountsAsZero() {
        val list = listOf(BookingStatus.COMPLETED to -100, BookingStatus.COMPLETED to 300)
        assertEquals(300, Earnings.attendedTotal(list))
    }

    @Test fun statsIgnoreExpiredBookings() {
        val stats = Earnings.stats(
            listOf(
                booking(1, BookingStatus.COMPLETED, 250),
                booking(2, BookingStatus.PENDING, 250),
                booking(3, BookingStatus.CANCELLED, 250),
                booking(4, BookingStatus.CONFIRMED, 250),
                booking(5, BookingStatus.EXPIRED, 250),
            ),
        )
        assertEquals(OwnerStats(total = 4, attended = 1, cancelled = 1, pending = 1, earnings = 250), stats)
    }
}

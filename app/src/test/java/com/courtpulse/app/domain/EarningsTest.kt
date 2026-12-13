package com.courtpulse.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class EarningsTest {

    @Test fun noBookingsEarnsZero() {
        assertEquals(0, Earnings.attendedTotal(emptyList()))
    }

    @Test fun sumsAttendedPrices() {
        val list = listOf(BookingStatus.ATTENDED to 250, BookingStatus.ATTENDED to 300)
        assertEquals(550, Earnings.attendedTotal(list))
    }

    @Test fun onlyAttendedBookingsCount() {
        val list = listOf(
            BookingStatus.ATTENDED to 250,
            BookingStatus.CONFIRMED to 400,
            BookingStatus.CANCELLED to 500,
            BookingStatus.NO_SHOW to 600,
        )
        assertEquals(250, Earnings.attendedTotal(list))
    }

    @Test fun noAttendedBookingsEarnsZero() {
        val list = listOf(BookingStatus.CONFIRMED to 400, BookingStatus.CANCELLED to 500, BookingStatus.NO_SHOW to 600)
        assertEquals(0, Earnings.attendedTotal(list))
    }

    @Test fun usesEachBookingOwnPrice() {
        // A price change of the court does not rewrite old bookings: each booking keeps its own price.
        val list = listOf(BookingStatus.ATTENDED to 200, BookingStatus.ATTENDED to 350)
        assertEquals(550, Earnings.attendedTotal(list))
    }

    @Test fun negativePriceCountsAsZero() {
        val list = listOf(BookingStatus.ATTENDED to -100, BookingStatus.ATTENDED to 300)
        assertEquals(300, Earnings.attendedTotal(list))
    }
}

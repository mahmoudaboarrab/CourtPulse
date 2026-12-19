package com.courtpulse.app.domain

/**
 * Owner statistics and earnings (pure, unit-tested). Everything is computed from the court's bookings
 * returned by the backend; nothing is stored on the device and the backend `owner/earnings` route is not used
 * (the server does not record earnings yet).
 */
object Earnings {

    /**
     * Total EGP of a court = sum of the prices of COMPLETED (attended) bookings only.
     * PENDING / CONFIRMED (not played yet), CANCELLED and EXPIRED bookings earn nothing; a negative price counts as 0.
     * [bookings] = (status, price) of the court's bookings.
     */
    fun attendedTotal(bookings: List<Pair<BookingStatus, Int>>): Int =
        bookings.sumOf { (status, price) -> if (status == BookingStatus.COMPLETED) price.coerceAtLeast(0) else 0 }

    /**
     * Dashboard numbers of one court. EXPIRED bookings (never paid, released by the server) are not counted at all.
     * [bookings] must already be limited to that court (see OwnerRepository.courtBookings).
     */
    fun stats(bookings: List<Booking>): OwnerStats {
        val real = bookings.filter { it.status != BookingStatus.EXPIRED }
        return OwnerStats(
            total = real.size,
            attended = real.count { it.status == BookingStatus.COMPLETED },
            cancelled = real.count { it.status == BookingStatus.CANCELLED },
            pending = real.count { it.status == BookingStatus.PENDING },
            earnings = attendedTotal(real.map { it.status to it.price }),
        )
    }
}
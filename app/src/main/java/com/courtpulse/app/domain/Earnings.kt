package com.courtpulse.app.domain

/**
 * Owner earnings (pure, unit-tested). Computed locally from the court's bookings; the backend
 * `owner/earnings` route is intentionally not used (Phase 4 spec).
 */
object Earnings {
    /**
     * Total EGP of a court = sum of the prices of ATTENDED bookings only.
     * CONFIRMED (not played yet), CANCELLED and NO_SHOW bookings earn nothing; a negative price counts as 0.
     * [bookings] = (status, price) of the court's bookings.
     */
    fun attendedTotal(bookings: List<Pair<BookingStatus, Int>>): Int =
        bookings.sumOf { (status, price) -> if (status == BookingStatus.ATTENDED) price.coerceAtLeast(0) else 0 }
}

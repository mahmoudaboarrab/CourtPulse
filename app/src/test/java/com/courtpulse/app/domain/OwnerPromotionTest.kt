package com.courtpulse.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class OwnerPromotionTest {
    private val now = 1_000_000L

    private fun decide(isOwner: Boolean, bannedUntil: Long?, upcoming: Int, confirmed: Boolean) =
        OwnerPromotion.decide(isOwner, bannedUntil, now, upcoming, confirmed)

    @Test fun bannedPlayerIsBlocked() {
        assertEquals(AddCourtDecision.Banned, decide(isOwner = false, bannedUntil = now + 1, upcoming = 0, confirmed = false))
    }

    @Test fun bannedPlayerStaysBlockedEvenAfterConfirmingTheCancellation() {
        assertEquals(AddCourtDecision.Banned, decide(isOwner = false, bannedUntil = now + 1, upcoming = 2, confirmed = true))
    }

    @Test fun banIsCheckedBeforeBookings() {
        assertEquals(AddCourtDecision.Banned, decide(isOwner = false, bannedUntil = now + 1, upcoming = 2, confirmed = false))
    }

    @Test fun bannedOwnerCannotAddAnotherCourt() {
        assertEquals(AddCourtDecision.Banned, decide(isOwner = true, bannedUntil = now + 1, upcoming = 0, confirmed = false))
    }

    @Test fun expiredBanNoLongerBlocks() {
        assertEquals(AddCourtDecision.Allowed, decide(isOwner = false, bannedUntil = now, upcoming = 0, confirmed = false))
        assertEquals(AddCourtDecision.Allowed, decide(isOwner = false, bannedUntil = now - 1, upcoming = 0, confirmed = false))
    }

    @Test fun playerWithUpcomingBookingsMustConfirmFirst() {
        assertEquals(AddCourtDecision.NeedsConfirmation(2), decide(isOwner = false, bannedUntil = null, upcoming = 2, confirmed = false))
    }

    @Test fun confirmedCancellationProceeds() {
        assertEquals(AddCourtDecision.Allowed, decide(isOwner = false, bannedUntil = null, upcoming = 2, confirmed = true))
    }

    @Test fun playerWithoutBookingsProceedsWithoutAsking() {
        assertEquals(AddCourtDecision.Allowed, decide(isOwner = false, bannedUntil = null, upcoming = 0, confirmed = false))
    }

    @Test fun ownerNeverNeedsConfirmation() {
        assertEquals(AddCourtDecision.Allowed, decide(isOwner = true, bannedUntil = null, upcoming = 3, confirmed = false))
    }
}

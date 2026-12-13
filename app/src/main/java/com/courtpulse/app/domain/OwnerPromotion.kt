package com.courtpulse.app.domain

/** Outcome of [OwnerPromotion.decide] for one "add court" attempt. */
sealed interface AddCourtDecision {
    /** Go ahead: add the court (and turn the account into an owner if it is still a player). */
    data object Allowed : AddCourtDecision

    /** Suspended account: adding a court is blocked until the ban ends. Becoming an owner never lifts a ban. */
    data object Banned : AddCourtDecision

    /** The account still holds [upcomingBookings] player bookings that the role switch would cancel: ask first. */
    data class NeedsConfirmation(val upcomingBookings: Int) : AddCourtDecision
}

/**
 * THE owner-promotion rule (pure, unit-tested). The repository only applies it:
 * - a banned account (bannedUntil > now) can't add a court, owner or not; the ban is never lifted here;
 * - a player's first court makes them an owner, which cancels their upcoming player bookings,
 *   so that only happens after the user confirmed it;
 * - an existing owner just adds another court.
 */
object OwnerPromotion {
    fun decide(
        isOwner: Boolean,
        bannedUntil: Long?,
        now: Long,
        upcomingPlayerBookings: Int,
        cancelConfirmed: Boolean,
    ): AddCourtDecision = when {
        bannedUntil != null && bannedUntil > now -> AddCourtDecision.Banned
        !isOwner && upcomingPlayerBookings > 0 && !cancelConfirmed -> AddCourtDecision.NeedsConfirmation(upcomingPlayerBookings)
        else -> AddCourtDecision.Allowed
    }
}

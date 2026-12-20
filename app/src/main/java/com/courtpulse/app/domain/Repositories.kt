package com.courtpulse.app.domain

import com.courtpulse.app.core.AppLanguage
import com.courtpulse.app.core.AppSettings
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalTime

/*
 * Repository interfaces = the seam between the UI and the backend.
 * Every implementation lives in data/remote and talks to the Laravel API (Retrofit).
 * Nothing is cached on the device: each call returns what the server says right now.
 * Every call can throw [com.courtpulse.app.core.CpException] (see ApiErrors for the codes).
 *
 * Not available yet (no route in the backend): confirming attendance, reporting a no-show, strikes/bans.
 */

interface SettingsRepository {
    /** Language and "terms accepted" flag: the only app preferences kept on the device. */
    val settings: Flow<AppSettings>
    suspend fun setLanguage(language: AppLanguage)
    suspend fun acceptTerms()
}

interface AuthRepository {
    /** Signed-in user, null when signed out. Updated by [signIn] / [signUp] / [restoreSession] / [logout]. */
    val currentUser: Flow<User?>

    /**
     * App start: when a saved token exists, asks the server who it belongs to (GET auth/me).
     * Returns null when there is no token or the server rejected it. Errors: NETWORK (keep the token, let the user retry).
     */
    suspend fun restoreSession(): User?

    /**
     * Creates the account (POST auth/register) and signs the user in. The role is chosen once, here.
     * Errors: NAME_REQUIRED, INVALID_PHONE, WEAK_PASSWORD, PASSWORDS_DONT_MATCH (checked locally by [AuthRules]),
     * PHONE_ALREADY_EXISTS, VALIDATION, NETWORK.
     */
    suspend fun signUp(form: SignUpForm): User

    /**
     * POST auth/login. [rememberMe] false = the session ends when the app is closed (token kept in memory only).
     * Errors: INVALID_PHONE, INVALID_CREDENTIALS, ACCOUNT_DISABLED, NETWORK.
     */
    suspend fun signIn(phone: String, password: String, rememberMe: Boolean): User

    /** POST auth/logout. The local session ends even if the server can't be reached. */
    suspend fun logout()
}

interface CourtRepository {
    /** GET fields (all pages). [query] searches the court name; [areaId] filters by area. */
    suspend fun courts(query: String? = null, areaId: Long? = null): List<Court>

    /** GET fields/{id}: with photos and working hours. Errors: NOT_FOUND. */
    suspend fun court(courtId: Long): Court

    /** GET fields/{id}/slots?date=. Only today or later (the server answers 422 for past dates). */
    suspend fun slots(courtId: Long, date: LocalDate): List<Slot>
}

interface BookingRepository {
    /**
     * POST bookings. Errors: SLOT_TAKEN, SLOT_CLOSED, SLOT_PAST, TOO_MANY_PENDING, FORBIDDEN (owner account), NETWORK.
     * The booking starts as PENDING until the backend confirms it.
     */
    suspend fun book(courtId: Long, date: LocalDate, start: LocalTime, end: LocalTime): Booking

    /** GET bookings (all pages, every status), newest first. */
    suspend fun myBookings(): List<Booking>

    suspend fun booking(bookingId: Long): Booking

    /** POST bookings/{id}/cancel. Errors: BOOKING_CANNOT_BE_CANCELLED, BOOKING_ALREADY_STARTED. */
    suspend fun cancel(bookingId: Long): Booking
}

/** Result of [OwnerRepository.addCourt]: the court exists even if some photos failed to upload. */
data class AddCourtResult(val court: Court, val failedPhotos: Int)

interface OwnerRepository {
    /** GET owner/fields (all pages). */
    suspend fun myCourts(): List<Court>

    /** GET owner/fields/{id}: with photos and working hours. */
    suspend fun myCourt(courtId: Long): Court

    /**
     * POST owner/fields, then the photos one request at a time (never creates the court twice when an upload fails).
     * Errors: VALIDATION, INVALID_PHONE (account phone), FORBIDDEN (player account), NETWORK.
     */
    suspend fun addCourt(form: NewCourtForm): AddCourtResult

    /** PATCH owner/fields/{id}. Only the changed values are sent. */
    suspend fun updateCourt(courtId: Long, edit: CourtEdit): Court

    /** DELETE owner/fields/{id}. Errors: COURT_HAS_UPCOMING_BOOKINGS. */
    suspend fun deleteCourt(courtId: Long)

    /** POST owner/fields/{id}/photos, one image per request. Errors: PHOTOS_LIMIT, PHOTO_TOO_LARGE. Reload the court afterwards. */
    suspend fun addPhotos(courtId: Long, photos: List<String>)

    suspend fun removePhoto(courtId: Long, photoId: Long)

    suspend fun setCoverPhoto(courtId: Long, photoId: Long)

    /**
     * GET owner/bookings of one court, every status: the default list (confirmed + completed) plus pending
     * and cancelled, newest first. The route has no court filter, so the court is filtered here.
     */
    suspend fun courtBookings(courtId: Long): List<Booking>
}

/** Local reminder notification shortly before a booking (nothing is stored by the app, WorkManager holds the job). */
interface ReminderScheduler {
    fun schedule(booking: Booking)
    fun cancel(bookingId: Long)
    fun cancelAll()
}

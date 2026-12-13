package com.courtpulse.app.domain

import com.courtpulse.app.core.AppLanguage
import com.courtpulse.app.core.AppSettings
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/*
 * Repository interfaces = the seam between UI and backend.
 * Today every interface is implemented by a Fake* class backed by Room (see di/BackendModule.kt).
 * To plug a real backend, implement these interfaces with Retrofit/Firebase and change the
 * bindings in BackendModule only. README.md lists the endpoints each method would need.
 */

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setLanguage(language: AppLanguage)
    suspend fun acceptTerms()
}

interface AuthRepository {
    /** Current signed-in user (null when signed out). */
    val currentUser: Flow<User?>
    suspend fun currentUserOnce(): User?

    /**
     * Creates an unverified account and e-mails a 6-digit code (valid 10 min).
     * Errors: NAME_REQUIRED, INVALID_EMAIL_FORMAT, WEAK_PASSWORD, PASSWORDS_DONT_MATCH, INVALID_PHONE, EMAIL_ALREADY_EXISTS.
     * Returns the normalized e-mail the code was sent to.
     */
    suspend fun signUp(form: SignUpForm): String
    /** Confirms the sign-up code and signs the user in. Errors: INVALID_OTP, OTP_EXPIRED, TOO_MANY_OTP_ATTEMPTS. */
    suspend fun verifyEmail(email: String, code: String): User
    /** New verification code. Errors: RESEND_TOO_SOON (60 s cooldown). */
    suspend fun resendVerificationCode(email: String)
    /** "Change e-mail" while verifying: moves the unverified account and sends a new code. Returns the new e-mail. */
    suspend fun changeSignUpEmail(currentEmail: String, newEmail: String): String
    /** Re-opening the code screen (e.g. after the app was closed): keeps the saved code while valid, else sends a new one. */
    suspend fun continueVerification(email: String)
    /** Errors: INVALID_EMAIL_FORMAT, INVALID_CREDENTIALS, EMAIL_NOT_VERIFIED. */
    suspend fun signIn(email: String, typed: String, rememberMe: Boolean): User
    /** Sends a reset code if the account exists (same answer either way). Errors: INVALID_EMAIL_FORMAT, RESEND_TOO_SOON. */
    suspend fun requestPasswordReset(email: String)
    /** Errors: WEAK_PASSWORD, PASSWORDS_DONT_MATCH, INVALID_OTP, OTP_EXPIRED, TOO_MANY_OTP_ATTEMPTS. */
    suspend fun resetPassword(email: String, code: String, fresh: String, again: String)

    /** Sets (or clears with null) the profile picture; also completes the first-sign-in photo step. */
    suspend fun updateProfilePicture(uri: String?)
    /** "تخطي" on the photo step. */
    suspend fun skipProfilePicture()
    /** Optional account mobile, validated + normalized to 01XXXXXXXXX; the owner's court phone is synced to it. */
    suspend fun updatePhone(phone: String)

    /** Milliseconds until a new code may be requested (0 = now). */
    suspend fun resendRemainingMs(email: String, purpose: OtpPurpose): Long
    /** Debug builds of the fake backend only: the live code, for the on-screen hint. Always null otherwise. */
    suspend fun debugOtp(email: String, purpose: OtpPurpose): String?
    /** App start: ends the session when the user signed in without "تذكرني". */
    suspend fun applyRememberMe()
    suspend fun logout()
}

interface CourtRepository {
    fun observeCourts(): Flow<List<Court>>
    fun observeCourt(courtId: Long): Flow<Court?>
    /** Slots of a day with their state (available / booked / closed / past). */
    fun observeSlots(courtId: Long, date: LocalDate): Flow<List<Slot>>
    /** Courts with a free slot starting within the next 2 hours ("متاح الآن" filter). */
    fun observeAvailableNow(): Flow<Set<Long>>
    fun observeFavorites(): Flow<List<Court>>
    fun observeFavoriteIds(): Flow<Set<Long>>
    suspend fun toggleFavorite(courtId: Long)
    /** Simulated network fetch (latency / error toggle) before first display. */
    suspend fun refresh()
}

interface BookingRepository {
    /** Atomic: DB unique index + transaction + unique 6-digit code. Throws SLOT_TAKEN on collision. */
    suspend fun book(courtId: Long, date: LocalDate, slotId: Int): Booking
    fun observeMyBookings(): Flow<List<Booking>>
    fun observeBooking(bookingId: Long): Flow<Booking?>
    /** Free until 4h before start; later = counted as a no-show. */
    suspend fun cancel(bookingId: Long): CancelOutcome
    /** "أنا موجود" → push to the owner "اللاعب وصل". */
    suspend fun imHere(bookingId: Long)
}

interface OwnerRepository {
    /** The signed-in owner's live courts (an owner may have several). */
    fun observeMyCourts(): Flow<List<Court>>
    /** One of the owner's courts; null if it isn't theirs or was deleted. */
    fun observeMyCourt(courtId: Long): Flow<Court?>
    /** Soft delete. Errors: COURT_HAS_UPCOMING_BOOKINGS (CONFIRMED bookings not ended yet, rule: [CourtRules.canDelete]). */
    suspend fun deleteCourt(courtId: Long)
    /** Upload photos (appended; max 5). Errors: PHOTOS_LIMIT. */
    suspend fun addPhotos(courtId: Long, photos: List<String>)
    /** Errors: PHOTOS_LIMIT (min 3), NOT_FOUND. */
    suspend fun removePhoto(courtId: Long, photo: String)
    /** The cover is the first photo. Errors: NOT_FOUND. */
    suspend fun setCoverPhoto(courtId: Long, photo: String)
    /**
     * "سجّل ملعبك": adds a court that is live at once (no admin review). Any signed-in account may call it;
     * the first court turns the account into an owner (rule: [OwnerPromotion.decide]).
     * A ban is never lifted: a banned account gets BANNED_CANNOT_ADD_COURT. If the role switch would cancel
     * upcoming player bookings and [cancelPlayerBookings] is false -> CONFIRM_CANCEL_PLAYER_BOOKINGS (ask, then retry with true).
     * Other errors: VALIDATION, PHONE_MISSING_FOR_VENUE.
     */
    suspend fun addCourt(form: NewCourtForm, cancelPlayerBookings: Boolean = false): Court
    /** Upcoming active bookings the signed-in account holds as a player (shown in the add-court confirmation). */
    suspend fun upcomingPlayerBookingsCount(): Int
    fun observeCourtBookings(courtId: Long): Flow<List<Booking>>
    fun observeStats(courtId: Long): Flow<OwnerStats>
    /** "تأكيد استلام الدفع + تأكيد الحجز" → ATTENDED. */
    suspend fun confirmPaymentAndAttendance(bookingId: Long)
    suspend fun setSlotClosed(courtId: Long, date: LocalDate, slotId: Int, closed: Boolean)
    suspend fun setDayClosed(courtId: Long, date: LocalDate, closed: Boolean)
    /** Details + hours only; photos have their own calls above. */
    suspend fun updateCourt(courtId: Long, edit: CourtEdit)
}

interface NoShowRepository {
    /** Owner: only ≥ 10 min after slot start (TimeUtils.canReportNoShowAt), else NO_SHOW_TOO_EARLY. 3 strikes → ban. */
    suspend fun report(bookingId: Long, note: String?)
    /** Player: "أنا كنت موجود". */
    suspend fun submitObjection(bookingId: Long, note: String?)
    /** Owner reply: accept cancels the report (and lifts a ban if strikes < 3). */
    suspend fun replyToObjection(bookingId: Long, accept: Boolean)
    fun observeMyStrikes(): Flow<Int>
    fun observePendingObjections(courtId: Long): Flow<Int>
    fun observeLog(bookingId: Long): Flow<List<LogEntry>>
}

interface RatingRepository {
    /** Only after ATTENDED, one rating per booking; updates the court average. */
    suspend fun rate(bookingId: Long, stars: Int, comment: String?)
}

interface NotificationRepository {
    /** Delivers now if [userId] is the active user, otherwise queues until they become active. */
    suspend fun notifyUser(userId: String, title: String, body: String, channel: String)
    suspend fun flushQueued(userId: String)
    suspend fun scheduleReminder(booking: Booking)
    /** Sends reminders for CONFIRMED bookings starting within the next hour (by the app clock). */
    suspend fun fireDueReminders()
}

interface DevRepository {
    fun observeUsers(): Flow<List<User>>
    suspend fun resetAllData()
    suspend fun switchUser(userId: String)
    suspend fun advanceClock(ms: Long)
    suspend fun resetClock()
    /** Moves the clock to 1h before the next CONFIRMED booking and fires reminders. */
    suspend fun jumpToOneHourBeforeNextBooking(): Boolean
    /** Moves the clock to 31 min after the start of the next CONFIRMED booking. */
    suspend fun jumpToThirtyMinAfterNextStart(): Boolean
    suspend fun setSimulateNetworkError(enabled: Boolean)
    suspend fun sendTestNotification()
}

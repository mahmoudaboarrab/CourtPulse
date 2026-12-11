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
    /** Sends a 6-digit OTP to [email]. Fake: always 123456 + local notification. */
    suspend fun requestOtp(email: String)
    suspend fun verifyOtp(email: String, code: String): User
    fun googleAccounts(): List<GoogleAccount>
    suspend fun signInWithGoogle(account: GoogleAccount): User
    /**
     * Sets the account mobile (blocking step after sign-up and for old accounts without one).
     * Validated + normalized to 01XXXXXXXXX; the owner's court phone is synced to it.
     */
    suspend fun updatePhone(phone: String)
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
    fun observeMyCourt(): Flow<Court?>
    fun observeCourtBookings(courtId: Long): Flow<List<Booking>>
    fun observeStats(courtId: Long): Flow<OwnerStats>
    /** "تأكيد استلام الدفع + تأكيد الحجز" → ATTENDED. */
    suspend fun confirmPaymentAndAttendance(bookingId: Long)
    suspend fun setSlotClosed(courtId: Long, date: LocalDate, slotId: Int, closed: Boolean)
    suspend fun setDayClosed(courtId: Long, date: LocalDate, closed: Boolean)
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

interface ApplicationRepository {
    suspend fun submit(form: ApplicationForm): OwnerApplication
    fun observeMine(): Flow<OwnerApplication?>
}

interface AdminRepository {
    fun observePending(): Flow<List<OwnerApplication>>
    suspend fun approve(applicationId: Long)
    suspend fun reject(applicationId: Long, reason: String)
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
    suspend fun setAutoApprove(enabled: Boolean)
    suspend fun sendTestNotification()
}

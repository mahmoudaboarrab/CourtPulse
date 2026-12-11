package com.courtpulse.app.data.fake

import android.database.sqlite.SQLiteConstraintException
import androidx.room.withTransaction
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.courtpulse.app.R
import com.courtpulse.app.core.AppClock
import com.courtpulse.app.core.AppLanguage
import com.courtpulse.app.core.AppSettings
import com.courtpulse.app.core.CpException
import com.courtpulse.app.core.ErrorCode
import com.courtpulse.app.core.FakeNetwork
import com.courtpulse.app.core.SettingsStore
import com.courtpulse.app.core.TimeUtils
import com.courtpulse.app.data.db.AppDatabase
import com.courtpulse.app.data.db.BookingFull
import com.courtpulse.app.data.db.ClosedSlotEntity
import com.courtpulse.app.data.db.CourtEntity
import com.courtpulse.app.data.db.EventLogEntity
import com.courtpulse.app.data.db.FavoriteEntity
import com.courtpulse.app.data.db.NoShowReportEntity
import com.courtpulse.app.data.db.OwnerApplicationEntity
import com.courtpulse.app.data.db.QueuedNotificationEntity
import com.courtpulse.app.data.db.RatingEntity
import com.courtpulse.app.data.db.UserEntity
import com.courtpulse.app.data.joinPhotos
import com.courtpulse.app.data.toDomain
import com.courtpulse.app.di.AppScope
import com.courtpulse.app.domain.AdminRepository
import com.courtpulse.app.domain.ApplicationForm
import com.courtpulse.app.domain.ApplicationRepository
import com.courtpulse.app.domain.ApplicationStatus
import com.courtpulse.app.domain.isGoogleMapsLink
import com.courtpulse.app.domain.maxCloseHour
import com.courtpulse.app.domain.normalizeEgyptianMobile
import com.courtpulse.app.domain.Area
import com.courtpulse.app.domain.AuthRepository
import com.courtpulse.app.domain.Booking
import com.courtpulse.app.domain.BookingRepository
import com.courtpulse.app.domain.BookingStatus
import com.courtpulse.app.domain.CancelOutcome
import com.courtpulse.app.domain.Court
import com.courtpulse.app.domain.CourtEdit
import com.courtpulse.app.domain.CourtRepository
import com.courtpulse.app.domain.DevRepository
import com.courtpulse.app.domain.GoogleAccount
import com.courtpulse.app.domain.LogEntry
import com.courtpulse.app.domain.NoShowRepository
import com.courtpulse.app.domain.NotificationRepository
import com.courtpulse.app.domain.OwnerApplication
import com.courtpulse.app.domain.OwnerRepository
import com.courtpulse.app.domain.OwnerStats
import com.courtpulse.app.domain.RatingRepository
import com.courtpulse.app.domain.ReportStatus
import com.courtpulse.app.domain.SettingsRepository
import com.courtpulse.app.domain.Slot
import com.courtpulse.app.domain.User
import com.courtpulse.app.domain.OtpPurpose
import com.courtpulse.app.domain.SignUpForm
import com.courtpulse.app.data.auth.AuthEngine
import com.courtpulse.app.BuildConfig
import com.courtpulse.app.domain.parseLatLng
import com.courtpulse.app.notifications.Notifier
import com.courtpulse.app.notifications.ReminderWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton
import com.courtpulse.app.domain.NoShowReport
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private fun List<BookingFull>.mapDomain() = map { it.toDomain() }
private fun List<CourtEntity>.mapCourts() = map { it.toDomain() }
private fun err(code: ErrorCode): Nothing = throw CpException(code)

// ───────────────────────────── Settings ─────────────────────────────

@Singleton
class FakeSettingsRepository @Inject constructor(private val store: SettingsStore) : SettingsRepository {
    override val settings: Flow<AppSettings> = store.settings
    override suspend fun setLanguage(language: AppLanguage) { store.setLanguage(language) }
    override suspend fun acceptTerms() { store.setTermsAccepted(true) }
}

// ───────────────────────────── Auth ─────────────────────────────

/**
 * E-mail + password auth on the fake backend. The rules live in [AuthEngine] (unit-tested); this class adds the
 * simulated network, the session ("تذكرني") and the profile-picture step. Codes are "e-mailed" by the bound
 * EmailSender (LogcatEmailSender: `adb logcat -s CourtPulseMail`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class FakeAuthRepository @Inject constructor(
    private val db: AppDatabase,
    private val store: SettingsStore,
    private val session: Session,
    private val network: FakeNetwork,
    private val notifications: NotificationRepository,
    private val engine: AuthEngine,
) : AuthRepository {
    override val currentUser: Flow<User?> = session.userId.flatMapLatest { id ->
        if (id == null) flowOf(null) else db.users().observe(id).map { it?.toDomain() }
    }

    override suspend fun currentUserOnce(): User? = session.userIdOrNull()?.let { db.users().get(it)?.toDomain() }

    override suspend fun signUp(form: SignUpForm): String {
        network.call()
        return engine.signUp(form).email
    }

    override suspend fun verifyEmail(email: String, code: String): User {
        network.call()
        // A fresh sign-up is remembered: the user just proved the mailbox on this device.
        return startSession(engine.verifyEmail(email, code), rememberMe = true)
    }

    override suspend fun resendVerificationCode(email: String) {
        network.call()
        engine.resendVerificationCode(email)
    }

    override suspend fun changeSignUpEmail(currentEmail: String, newEmail: String): String {
        network.call()
        return engine.changeSignUpEmail(currentEmail, newEmail).email
    }

    override suspend fun continueVerification(email: String) {
        network.call()
        engine.continueVerification(email)
    }

    override suspend fun signIn(email: String, typed: String, rememberMe: Boolean): User {
        network.call()
        return startSession(engine.signIn(email, typed), rememberMe)
    }

    override suspend fun requestPasswordReset(email: String) {
        network.call()
        engine.requestPasswordReset(email)
    }

    override suspend fun resetPassword(email: String, code: String, fresh: String, again: String) {
        network.call()
        engine.resetPassword(email, code, fresh, again)
    }

    override fun googleAccounts(): List<GoogleAccount> = GOOGLE_ACCOUNTS

    override suspend fun signInWithGoogle(account: GoogleAccount): User {
        network.call()
        return startSession(engine.signInWithGoogle(account.name, account.email), rememberMe = true)
    }

    private suspend fun startSession(user: UserEntity, rememberMe: Boolean): User {
        store.setSession(user.id, rememberMe)
        notifications.flushQueued(user.id)
        return user.toDomain()
    }

    override suspend fun updateProfilePicture(uri: String?) {
        val u = session.requireUser()
        network.call()
        db.users().update(u.copy(avatarUri = uri, avatarPromptDone = true))
    }

    override suspend fun skipProfilePicture() {
        val u = session.requireUser()
        if (!u.avatarPromptDone) db.users().update(u.copy(avatarPromptDone = true))
    }

    override suspend fun resendRemainingMs(email: String, purpose: OtpPurpose): Long = engine.resendRemainingMs(email, purpose)

    override suspend fun debugOtp(email: String, purpose: OtpPurpose): String? =
        if (BuildConfig.DEBUG) engine.peekCode(email, purpose) else null

    override suspend fun applyRememberMe() {
        val s = store.current()
        if (s.userId != null && !s.rememberMe) store.setUser(null)
    }

    override suspend fun updatePhone(phone: String) {
        val u = session.requireUser()
        val normalized = normalizeEgyptianMobile(phone) ?: err(ErrorCode.INVALID_PHONE)
        network.call()
        db.withTransaction {
            db.users().update(u.copy(phone = normalized))
            // Sync: the court phone always mirrors the owner's account phone.
            db.courts().firstOwnedBy(u.id)?.let { c -> if (c.phone != normalized) db.courts().update(c.copy(phone = normalized)) }
        }
    }

    override suspend fun logout() { store.setUser(null) }

    companion object {
        val GOOGLE_ACCOUNTS = listOf(
            GoogleAccount("أحمد طارق", DatabaseSeeder.TEST_PLAYER_EMAIL),
            GoogleAccount("Sara Mostafa", "sara.mostafa@gmail.com"),
            GoogleAccount("Youssef Ali", "youssef.ali@gmail.com"),
        )
    }
}

// ───────────────────────────── Courts ─────────────────────────────

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class FakeCourtRepository @Inject constructor(
    private val db: AppDatabase,
    private val session: Session,
    private val clock: AppClock,
    private val network: FakeNetwork,
) : CourtRepository {
    override fun observeCourts(): Flow<List<Court>> = db.courts().observeAll().map { it.mapCourts() }

    override fun observeCourt(courtId: Long): Flow<Court?> = db.courts().observe(courtId).map { it?.toDomain() }

    override fun observeSlots(courtId: Long, date: LocalDate): Flow<List<Slot>> {
        val d = date.toString()
        return combine(
            db.courts().observe(courtId),
            db.bookings().observeActiveForDay(courtId, d),
            db.courts().observeClosed(courtId, d),
            nowTicker(clock),
        ) { court, active, closed, now ->
            if (court == null) emptyList() else buildSlots(court.toDomain(), date, active, closed, now)
        }
    }

    override fun observeAvailableNow(): Flow<Set<Long>> =
        nowTicker(clock).map { TimeUtils.today(it) }.distinctUntilChanged().flatMapLatest { today ->
            val days = listOf(today.minusDays(1), today)
            val dates = days.map { it.toString() }
            combine(
                db.courts().observeAll(),
                db.bookings().observeActiveOnDates(dates),
                db.courts().observeClosedOnDates(dates),
                nowTicker(clock),
            ) { courts, active, closed, now ->
                val booked = active.map { Triple(it.courtId, it.date, it.slotId) }.toSet()
                val shut = closed.map { Triple(it.courtId, it.date, it.slotId) }.toSet()
                courts.map { it.toDomain() }.filter { c ->
                    days.any { d ->
                        val ds = d.toString()
                        Triple(c.id, ds, -1) !in shut && c.slotIds.any { s ->
                            val st = TimeUtils.slotStart(d, s)
                            st > now && st <= now + AVAILABLE_NOW_WINDOW_MS &&
                                Triple(c.id, ds, s) !in booked && Triple(c.id, ds, s) !in shut
                        }
                    }
                }.map { it.id }.toSet()
            }
        }

    override fun observeFavorites(): Flow<List<Court>> = session.userId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else db.courts().observeFavorites(id).map { it.mapCourts() }
    }

    override fun observeFavoriteIds(): Flow<Set<Long>> = session.userId.flatMapLatest { id ->
        if (id == null) flowOf(emptySet()) else db.courts().observeFavoriteIds(id).map { it.toSet() }
    }

    override suspend fun toggleFavorite(courtId: Long) {
        val uid = session.requirePlayer().id
        if (db.courts().removeFavorite(uid, courtId) == 0) {
            db.courts().addFavorite(FavoriteEntity(uid, courtId, clock.now()))
        }
    }

    override suspend fun refresh() = network.call()

    companion object { const val AVAILABLE_NOW_WINDOW_MS = 2 * TimeUtils.HOUR_MS }
}

// ───────────────────────────── Bookings ─────────────────────────────

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class FakeBookingRepository @Inject constructor(
    private val db: AppDatabase,
    private val session: Session,
    private val clock: AppClock,
    private val network: FakeNetwork,
    private val engine: BookingEngine,
    private val notifications: NotificationRepository,
    private val strikes: StrikePolicy,
    private val texts: Texts,
) : BookingRepository {

    override suspend fun book(courtId: Long, date: LocalDate, slotId: Int): Booking {
        val user = session.requirePlayer()
        if (user.toDomain().isBanned(clock.now())) err(ErrorCode.BANNED)
        network.call()
        val court = db.courts().get(courtId)?.toDomain() ?: err(ErrorCode.NOT_FOUND)
        if (slotId !in court.slotIds) err(ErrorCode.VALIDATION)
        if (date.isAfter(TimeUtils.today(clock.now()).plusDays(TimeUtils.BOOKING_DAYS_AHEAD - 1L))) err(ErrorCode.VALIDATION)
        val startAt = TimeUtils.slotStart(date, slotId)
        if (startAt <= clock.now()) err(ErrorCode.SLOT_PAST)
        if (db.courts().isClosed(courtId, date.toString(), slotId) > 0) err(ErrorCode.SLOT_CLOSED)
        val id = engine.book(courtId, user.id, date, slotId, startAt, court.pricePerHour, clock.now())
        val booking = db.bookings().getFull(id)!!.toDomain()
        db.noShows().log(EventLogEntity(userId = user.id, bookingId = id, type = "BOOKED", details = booking.code, at = clock.now()))
        val lang = texts.lang()
        notifications.notifyUser(
            user.id, texts.get(R.string.notif_booking_title),
            texts.get(R.string.notif_booking_body, court.displayName(lang), TimeUtils.dayMonth(date, lang), booking.timeRange, booking.code),
            Notifier.CH_BOOKINGS,
        )
        notifications.scheduleReminder(booking)
        return booking
    }

    override fun observeMyBookings(): Flow<List<Booking>> = session.userId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else db.bookings().observeFullForPlayer(id).map { it.mapDomain() }
    }

    override fun observeBooking(bookingId: Long): Flow<Booking?> = db.bookings().observeFull(bookingId).map { it?.toDomain() }

    override suspend fun cancel(bookingId: Long): CancelOutcome {
        val uid = session.requirePlayer().id
        val b = db.bookings().get(bookingId) ?: err(ErrorCode.NOT_FOUND)
        if (b.playerId != uid || b.status != BookingStatus.CONFIRMED.name) err(ErrorCode.INVALID_STATE)
        network.call()
        val now = clock.now()
        return if (b.startAt - now >= TimeUtils.FREE_CANCEL_WINDOW_MS) {
            db.bookings().update(b.copy(status = BookingStatus.CANCELLED.name, activeLock = null, cancelledAt = now))
            db.noShows().log(EventLogEntity(userId = uid, bookingId = b.id, type = "CANCELLED", details = null, at = now))
            CancelOutcome.FREE
        } else {
            // Late cancellation = No-show (strike). The slot is released for other players.
            val court = db.courts().get(b.courtId)
            db.withTransaction {
                db.bookings().update(b.copy(status = BookingStatus.NO_SHOW.name, activeLock = null, cancelledAt = now))
                db.noShows().insert(
                    NoShowReportEntity(
                        bookingId = b.id, courtId = b.courtId, playerId = uid, ownerId = court?.ownerId,
                        note = LATE_CANCEL_NOTE, createdAt = now, status = ReportStatus.ACTIVE.name,
                        strikeNumber = db.noShows().activeStrikes(uid) + 1,
                    ),
                )
                db.noShows().log(EventLogEntity(userId = uid, bookingId = b.id, type = "LATE_CANCEL", details = null, at = now))
            }
            strikes.afterStrike(uid)
            CancelOutcome.LATE_COUNTED_AS_NO_SHOW
        }
    }

    override suspend fun imHere(bookingId: Long) {
        val uid = session.requirePlayer().id
        val b = db.bookings().get(bookingId) ?: err(ErrorCode.NOT_FOUND)
        if (b.playerId != uid || b.status != BookingStatus.CONFIRMED.name) err(ErrorCode.INVALID_STATE)
        val now = clock.now()
        if (now < b.startAt - IM_HERE_WINDOW_MS) err(ErrorCode.IM_HERE_TOO_EARLY)
        if (now >= b.startAt + TimeUtils.HOUR_MS) err(ErrorCode.INVALID_STATE)
        if (b.arrivedAt != null) return // already announced -> don't spam the owner
        network.call()
        db.bookings().update(b.copy(arrivedAt = now))
        db.noShows().log(EventLogEntity(userId = uid, bookingId = b.id, type = "ARRIVED", details = null, at = now))
        val court = db.courts().get(b.courtId) ?: return
        val player = db.users().get(uid)
        court.ownerId?.let { owner ->
            notifications.notifyUser(
                owner, texts.get(R.string.notif_arrived_title),
                texts.get(R.string.notif_arrived_body, player?.name.orEmpty(), TimeUtils.slotRange(b.slotId), b.code),
                Notifier.CH_OWNER,
            )
        }
    }

    companion object {
        const val LATE_CANCEL_NOTE = NoShowReport.LATE_CANCEL_NOTE
        /** "أنا موجود" is enabled from 30 minutes before the slot. */
        const val IM_HERE_WINDOW_MS = 30 * TimeUtils.MINUTE_MS
    }
}

// ───────────────────────────── Owner ─────────────────────────────

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class FakeOwnerRepository @Inject constructor(
    private val db: AppDatabase,
    private val session: Session,
    private val clock: AppClock,
    private val network: FakeNetwork,
    private val notifications: NotificationRepository,
    private val texts: Texts,
) : OwnerRepository {
    override fun observeMyCourt(): Flow<Court?> = session.userId.flatMapLatest { id ->
        if (id == null) flowOf(null) else db.courts().observeFirstOwnedBy(id).map { it?.toDomain() }
    }

    override fun observeCourtBookings(courtId: Long): Flow<List<Booking>> =
        db.bookings().observeFullForCourt(courtId).map { it.mapDomain() }

    override fun observeStats(courtId: Long): Flow<OwnerStats> = combine(
        observeCourtBookings(courtId), db.noShows().observePendingObjections(courtId),
    ) { list, pending ->
        OwnerStats(
            total = list.size,
            attended = list.count { it.status == BookingStatus.ATTENDED },
            cancelled = list.count { it.status == BookingStatus.CANCELLED },
            noShow = list.count { it.status == BookingStatus.NO_SHOW },
            pendingObjections = pending,
        )
    }

    private suspend fun requireOwnerOf(courtId: Long): CourtEntity {
        val uid = session.requireUserId()
        val c = db.courts().get(courtId) ?: err(ErrorCode.NOT_FOUND)
        if (c.ownerId != uid) err(ErrorCode.INVALID_STATE)
        return c
    }

    override suspend fun confirmPaymentAndAttendance(bookingId: Long) {
        val b = db.bookings().get(bookingId) ?: err(ErrorCode.NOT_FOUND)
        val court = requireOwnerOf(b.courtId)
        if (b.status != BookingStatus.CONFIRMED.name) err(ErrorCode.INVALID_STATE)
        network.call()
        val now = clock.now()
        db.bookings().update(b.copy(status = BookingStatus.ATTENDED.name, confirmedAt = now))
        db.noShows().log(EventLogEntity(userId = court.ownerId, bookingId = b.id, type = "ATTENDED", details = null, at = now))
        val lang = texts.lang()
        notifications.notifyUser(
            b.playerId, texts.get(R.string.notif_attended_title),
            texts.get(R.string.notif_attended_body, court.toDomain().displayName(lang)), Notifier.CH_BOOKINGS,
        )
    }

    override suspend fun setSlotClosed(courtId: Long, date: LocalDate, slotId: Int, closed: Boolean) {
        requireOwnerOf(courtId)
        network.call()
        val d = date.toString()
        if (closed) {
            if (db.bookings().findActive(courtId, d, slotId) != null) err(ErrorCode.BOOKED_SLOT_LOCKED)
            if (TimeUtils.slotStart(date, slotId) <= clock.now()) err(ErrorCode.PAST_SLOT_LOCKED)
            db.courts().closeSlot(ClosedSlotEntity(courtId, d, slotId))
        } else {
            if (TimeUtils.slotStart(date, slotId) <= clock.now()) err(ErrorCode.PAST_SLOT_LOCKED)
            db.courts().openSlot(courtId, d, slotId)
            db.courts().openSlot(courtId, d, -1)
        }
    }

    override suspend fun setDayClosed(courtId: Long, date: LocalDate, closed: Boolean) {
        val court = requireOwnerOf(courtId).toDomain()
        network.call()
        val d = date.toString()
        if (closed) {
            // Only empty future slots can be closed; booked ones stay open.
            val now = clock.now()
            court.slotIds.forEach { id ->
                if (TimeUtils.slotStart(date, id) > now && db.bookings().findActive(courtId, d, id) == null) {
                    db.courts().closeSlot(ClosedSlotEntity(courtId, d, id))
                }
            }
        } else {
            db.courts().openDay(courtId, d)
        }
    }

    override suspend fun updateCourt(courtId: Long, edit: CourtEdit) {
        val c = requireOwnerOf(courtId)
        // Working hours are edited only here. Phone: never from this screen (it mirrors the account phone).
        if (edit.name.isBlank() || edit.pricePerHour <= 0 || !isGoogleMapsLink(edit.mapsLink) ||
            edit.openHour !in 0..23 || edit.closeHour <= edit.openHour || edit.closeHour > maxCloseHour(edit.openHour)
        ) {
            err(ErrorCode.VALIDATION)
        }
        network.call()
        val ll = parseLatLng(edit.mapsLink)
        db.courts().update(
            c.copy(
                name = edit.name.trim(),
                nameEn = if (edit.name.trim() == c.name) c.nameEn else edit.name.trim(),
                lat = ll?.first ?: c.lat, lng = ll?.second ?: c.lng,
                surface = edit.surface.name, pricePerHour = edit.pricePerHour,
                hasLight = edit.hasLight, hasShower = edit.hasShower, hasParking = edit.hasParking, hasCafeteria = edit.hasCafeteria,
                openHour = edit.openHour, closeHour = edit.closeHour, workingHoursText = null,
                photos = edit.photos.ifEmpty { c.photos.split('|') }.joinPhotos(),
            ),
        )
    }
}

// ───────────────────────────── No-show ─────────────────────────────

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class FakeNoShowRepository @Inject constructor(
    private val db: AppDatabase,
    private val session: Session,
    private val clock: AppClock,
    private val network: FakeNetwork,
    private val notifications: NotificationRepository,
    private val strikes: StrikePolicy,
    private val texts: Texts,
) : NoShowRepository {

    override suspend fun report(bookingId: Long, note: String?) {
        val uid = session.requireUserId()
        val b = db.bookings().get(bookingId) ?: err(ErrorCode.NOT_FOUND)
        val court = db.courts().get(b.courtId) ?: err(ErrorCode.NOT_FOUND)
        if (court.ownerId != uid || b.status != BookingStatus.CONFIRMED.name) err(ErrorCode.INVALID_STATE)
        val now = clock.now()
        if (!TimeUtils.canReportNoShowAt(b.startAt, now)) err(ErrorCode.NO_SHOW_TOO_EARLY)
        network.call()
        db.withTransaction {
            db.bookings().update(b.copy(status = BookingStatus.NO_SHOW.name))
            db.noShows().insert(
                NoShowReportEntity(
                    bookingId = b.id, courtId = b.courtId, playerId = b.playerId, ownerId = uid,
                    note = note?.trim()?.ifBlank { null }, createdAt = now, status = ReportStatus.ACTIVE.name,
                    strikeNumber = db.noShows().activeStrikes(b.playerId) + 1,
                ),
            )
            db.noShows().log(EventLogEntity(userId = uid, bookingId = b.id, type = "NO_SHOW_REPORTED", details = note, at = now))
        }
        strikes.afterStrike(b.playerId)
    }

    override suspend fun submitObjection(bookingId: Long, note: String?) {
        val uid = session.requirePlayer().id
        val r = db.noShows().forBooking(bookingId) ?: err(ErrorCode.NOT_FOUND)
        if (r.playerId != uid || r.status != ReportStatus.ACTIVE.name || r.note == NoShowReport.LATE_CANCEL_NOTE) {
            err(ErrorCode.INVALID_STATE)
        }
        network.call()
        val now = clock.now()
        db.noShows().update(r.copy(status = ReportStatus.OBJECTION_PENDING.name, objectionNote = note?.trim()?.ifBlank { null }, objectionAt = now))
        db.noShows().log(EventLogEntity(userId = uid, bookingId = bookingId, type = "OBJECTION", details = note, at = now))
        val player = db.users().get(uid)
        val owner = r.ownerId ?: db.courts().get(r.courtId)?.ownerId
        owner?.let {
            notifications.notifyUser(
                it, texts.get(R.string.notif_objection_title),
                texts.get(R.string.notif_objection_body, player?.name.orEmpty()), Notifier.CH_OWNER,
            )
        }
    }

    override suspend fun replyToObjection(bookingId: Long, accept: Boolean) {
        val uid = session.requireUserId()
        val r = db.noShows().forBooking(bookingId) ?: err(ErrorCode.NOT_FOUND)
        val court = db.courts().get(r.courtId) ?: err(ErrorCode.NOT_FOUND)
        if (court.ownerId != uid || r.status != ReportStatus.OBJECTION_PENDING.name) err(ErrorCode.INVALID_STATE)
        network.call()
        val now = clock.now()
        db.withTransaction {
            db.noShows().update(
                r.copy(status = if (accept) ReportStatus.CANCELLED.name else ReportStatus.OBJECTION_REJECTED.name, repliedAt = now),
            )
            if (accept) {
                db.bookings().get(bookingId)?.let { b ->
                    // Player was there → the booking counts as attended (rating becomes available).
                    db.bookings().update(b.copy(status = BookingStatus.ATTENDED.name, confirmedAt = now, activeLock = 1.takeIf { b.activeLock != null }))
                }
            }
            db.noShows().log(
                EventLogEntity(userId = uid, bookingId = bookingId, type = if (accept) "OBJECTION_ACCEPTED" else "OBJECTION_REJECTED", details = null, at = now),
            )
        }
        if (accept) strikes.afterStrikeRemoved(r.playerId)
        notifications.notifyUser(
            r.playerId,
            texts.get(if (accept) R.string.notif_objection_accepted_title else R.string.notif_objection_rejected_title),
            texts.get(if (accept) R.string.notif_objection_accepted_body else R.string.notif_objection_rejected_body),
            Notifier.CH_NO_SHOW,
        )
    }

    override fun observeMyStrikes(): Flow<Int> = session.userId.flatMapLatest { id ->
        if (id == null) flowOf(0) else db.noShows().observeActiveStrikes(id)
    }

    override fun observePendingObjections(courtId: Long): Flow<Int> = db.noShows().observePendingObjections(courtId)

    override fun observeLog(bookingId: Long): Flow<List<LogEntry>> =
        db.noShows().observeLog(bookingId).map { l -> l.map { LogEntry(it.type, it.details, it.at) } }
}

// ───────────────────────────── Ratings ─────────────────────────────

@Singleton
class FakeRatingRepository @Inject constructor(
    private val db: AppDatabase,
    private val session: Session,
    private val clock: AppClock,
    private val network: FakeNetwork,
) : RatingRepository {
    override suspend fun rate(bookingId: Long, stars: Int, comment: String?) {
        val uid = session.requirePlayer().id
        val b = db.bookings().get(bookingId) ?: err(ErrorCode.NOT_FOUND)
        if (b.playerId != uid) err(ErrorCode.INVALID_STATE)
        if (b.status != BookingStatus.ATTENDED.name) err(ErrorCode.NOT_ATTENDED)
        if (stars !in 1..5) err(ErrorCode.VALIDATION)
        network.call()
        try {
            db.withTransaction {
                db.misc().insertRating(
                    RatingEntity(bookingId = b.id, courtId = b.courtId, playerId = uid, stars = stars, comment = comment?.trim()?.ifBlank { null }, createdAt = clock.now()),
                )
                val c = db.courts().get(b.courtId) ?: err(ErrorCode.NOT_FOUND)
                db.courts().update(c.copy(ratingSum = c.ratingSum + stars, ratingCount = c.ratingCount + 1))
            }
        } catch (e: SQLiteConstraintException) {
            err(ErrorCode.ALREADY_RATED)
        }
    }
}

// ───────────────────────────── Owner applications + mock admin ─────────────────────────────

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class FakeAdminRepository @Inject constructor(
    private val db: AppDatabase,
    private val clock: AppClock,
    private val network: FakeNetwork,
    private val notifications: NotificationRepository,
    private val texts: Texts,
) : AdminRepository {
    override fun observePending(): Flow<List<OwnerApplication>> = combine(
        db.misc().observePendingApplications(), db.users().observeAll(),
    ) { apps, users ->
        val names = users.associate { it.id to it.name }
        apps.map { it.toDomain(names[it.userId].orEmpty()) }
    }

    override suspend fun approve(applicationId: Long) {
        val a = db.misc().getApplication(applicationId) ?: err(ErrorCode.NOT_FOUND)
        if (a.status != ApplicationStatus.PENDING.name) return
        if (db.users().get(a.userId)?.isOwner == true) err(ErrorCode.INVALID_STATE) // one court per owner account
        network.call()
        val now = clock.now()
        val ll = parseLatLng(a.mapsLink) ?: (30.0444 to 31.2357)
        val hours = parseWorkingHours(a.workingHours) ?: (16 to 26)
        db.withTransaction {
            val courtId = db.courts().insert(
                CourtEntity(
                    ownerId = a.userId, name = a.courtName, nameEn = a.courtName, area = Area.guess(a.address).name,
                    address = a.address, addressEn = a.address, lat = ll.first, lng = ll.second,
                    // Court phone = the owner account phone at approval time (kept in sync by updatePhone).
                    phone = db.users().get(a.userId)?.phone?.let(::normalizeEgyptianMobile) ?: a.phone,
                    surface = a.surface, format = 5, pricePerHour = a.pricePerHour,
                    openHour = hours.first, closeHour = hours.second,
                    hasLight = a.hasLight, hasShower = a.hasShower, hasParking = a.hasParking, hasCafeteria = a.hasCafeteria,
                    photos = a.photos.ifBlank { "court_6_1|court_6_2|court_6_3" },
                    ratingSum = 0, ratingCount = 0, workingHoursText = a.workingHours.ifBlank { null },
                ),
            )
            db.misc().updateApplication(a.copy(status = ApplicationStatus.APPROVED.name, decidedAt = now, courtId = courtId))
            // Role switch: the account stops being a player. Its upcoming player bookings are cancelled
            // for free (slots released) and any player ban no longer applies.
            db.bookings().activeUpcomingForPlayer(a.userId, now).forEach { b ->
                db.bookings().update(b.copy(status = BookingStatus.CANCELLED.name, activeLock = null, cancelledAt = now))
                db.noShows().log(EventLogEntity(userId = a.userId, bookingId = b.id, type = "CANCELLED", details = "ROLE_CHANGED_TO_OWNER", at = now))
            }
            db.users().get(a.userId)?.let { db.users().update(it.copy(isOwner = true, bannedUntil = null)) }
            db.noShows().log(EventLogEntity(userId = a.userId, bookingId = null, type = "APPLICATION_APPROVED", details = "$courtId", at = now))
        }
        notifications.notifyUser(a.userId, texts.get(R.string.notif_app_approved_title), texts.get(R.string.notif_app_approved_body), Notifier.CH_OWNER)
    }

    override suspend fun reject(applicationId: Long, reason: String) {
        val a = db.misc().getApplication(applicationId) ?: err(ErrorCode.NOT_FOUND)
        if (a.status != ApplicationStatus.PENDING.name) return
        if (reason.isBlank()) err(ErrorCode.VALIDATION)
        network.call()
        val now = clock.now()
        db.misc().updateApplication(a.copy(status = ApplicationStatus.REJECTED.name, rejectReason = reason.trim(), decidedAt = now))
        db.noShows().log(EventLogEntity(userId = a.userId, bookingId = null, type = "APPLICATION_REJECTED", details = reason, at = now))
        notifications.notifyUser(a.userId, texts.get(R.string.notif_app_rejected_title), texts.get(R.string.notif_app_rejected_body, reason.trim()), Notifier.CH_OWNER)
    }
}

/** "16-26", "4م - 2ص", "16:00 - 02:00" → (open, close) with close > 24 for after-midnight. */
fun parseWorkingHours(text: String): Pair<Int, Int>? {
    val nums = Regex("(\\d{1,2})(?::\\d{2})?\\s*([صمapAP]?)").findAll(text).toList()
    if (nums.size < 2) return null
    fun hour(m: MatchResult): Int {
        var h = m.groupValues[1].toInt()
        val s = m.groupValues[2].lowercase()
        if ((s == "م" || s == "p") && h < 12) h += 12
        if ((s == "ص" || s == "a") && h == 12) h = 0
        return h
    }
    val open = hour(nums[0]).takeIf { it in 0..23 } ?: return null
    var close = hour(nums[1])
    if (close <= open) close += 24
    if (close > 30 || close - open > 24) return null
    return open to close
}

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class FakeApplicationRepository @Inject constructor(
    private val db: AppDatabase,
    private val session: Session,
    private val clock: AppClock,
    private val network: FakeNetwork,
    private val store: SettingsStore,
    private val admin: FakeAdminRepository,
    @AppScope private val scope: CoroutineScope,
) : ApplicationRepository {
    override suspend fun submit(form: ApplicationForm): OwnerApplication {
        val user = session.requirePlayer()
        // A pending request must be answered first, otherwise approving both would create two courts.
        if (db.misc().latestApplication(user.id)?.status == ApplicationStatus.PENDING.name) err(ErrorCode.INVALID_STATE)
        // The court phone is the applicant's account phone: it must exist and be a valid Egyptian mobile.
        val phone = user.phone?.let(::normalizeEgyptianMobile) ?: err(ErrorCode.PHONE_MISSING_FOR_VENUE)
        if (form.courtName.isBlank() || form.address.isBlank() ||
            !isGoogleMapsLink(form.mapsLink) || form.pricePerHour <= 0 || parseWorkingHours(form.workingHours) == null
        ) {
            err(ErrorCode.VALIDATION)
        }
        network.call()
        val now = clock.now()
        val entity = OwnerApplicationEntity(
            userId = user.id, courtName = form.courtName.trim(), address = form.address.trim(), mapsLink = form.mapsLink.trim(),
            phone = phone, surface = form.surface.name, pricePerHour = form.pricePerHour,
            workingHours = form.workingHours.trim(), hasLight = form.hasLight, hasShower = form.hasShower,
            hasParking = form.hasParking, hasCafeteria = form.hasCafeteria, photos = form.photos.joinPhotos(),
            status = ApplicationStatus.PENDING.name, rejectReason = null, createdAt = now, decidedAt = null, courtId = null,
        )
        val id = db.misc().insertApplication(entity)
        db.noShows().log(EventLogEntity(userId = user.id, bookingId = null, type = "APPLICATION_SUBMITTED", details = "$id", at = now))
        if (store.current().autoApprove) {
            scope.launch {
                delay(AUTO_APPROVE_MS)
                runCatching { admin.approve(id) }
            }
        }
        return entity.copy(id = id).toDomain(user.name)
    }

    override fun observeMine(): Flow<OwnerApplication?> = session.userId.flatMapLatest { id ->
        if (id == null) flowOf(null) else combine(db.misc().observeLatestApplication(id), db.users().observe(id)) { a, u ->
            a?.toDomain(u?.name.orEmpty())
        }
    }

    companion object { const val AUTO_APPROVE_MS = 30_000L }
}

// ───────────────────────────── Notifications ─────────────────────────────

@Singleton
class FakeNotificationRepository @Inject constructor(
    private val db: AppDatabase,
    private val store: SettingsStore,
    private val notifier: Notifier,
    private val clock: AppClock,
    private val texts: Texts,
    private val workManager: Provider<WorkManager>,
) : NotificationRepository {
    override suspend fun notifyUser(userId: String, title: String, body: String, channel: String) {
        if (store.current().userId == userId) {
            notifier.show(title, body, channel)
        } else {
            db.misc().queueNotification(
                QueuedNotificationEntity(userId = userId, title = title, body = body, channel = channel, createdAt = clock.now(), delivered = false),
            )
        }
    }

    private val flushMutex = Mutex()

    /** Serialized: sign-in and AppViewModel both flush on user change; without the lock both read the same rows. */
    override suspend fun flushQueued(userId: String) = flushMutex.withLock {
        val pending = db.misc().undelivered(userId)
        if (pending.isEmpty()) return@withLock
        db.misc().markDeliveredIds(pending.map { it.id })
        pending.forEach { notifier.show(it.title, it.body, it.channel) }
    }

    override suspend fun scheduleReminder(booking: Booking) {
        val delayMs = (booking.startAt - TimeUtils.REMINDER_BEFORE_MS - clock.now()).coerceAtLeast(0)
        runCatching {
            val req = OneTimeWorkRequestBuilder<ReminderWorker>().setInitialDelay(delayMs, TimeUnit.MILLISECONDS).build()
            workManager.get().enqueueUniqueWork("reminder_${booking.id}", ExistingWorkPolicy.REPLACE, req)
        }
    }

    override suspend fun fireDueReminders() {
        val now = clock.now()
        val lang = texts.lang()
        db.bookings().dueReminders(now, now + TimeUtils.REMINDER_BEFORE_MS).forEach { b ->
            db.bookings().update(b.copy(reminderSent = true))
            val court = db.courts().get(b.courtId)?.toDomain() ?: return@forEach
            notifyUser(
                b.playerId, texts.get(R.string.notif_reminder_title),
                texts.get(R.string.notif_reminder_body, court.displayName(lang), TimeUtils.slotRange(b.slotId), b.code),
                Notifier.CH_REMINDERS,
            )
        }
    }
}

// ───────────────────────────── Dev Tools ─────────────────────────────

@Singleton
class FakeDevRepository @Inject constructor(
    private val db: AppDatabase,
    private val store: SettingsStore,
    private val clock: AppClock,
    private val seeder: DatabaseSeeder,
    private val notifications: NotificationRepository,
    private val notifier: Notifier,
    private val texts: Texts,
    private val workManager: Provider<WorkManager>,
) : DevRepository {
    override fun observeUsers(): Flow<List<User>> = db.users().observeAll().map { l -> l.map { it.toDomain() } }

    override suspend fun resetAllData() {
        runCatching { workManager.get().cancelAllWork() }
        withContext(Dispatchers.IO) { db.clearAllTables() }
        clock.setOffset(0)
        store.clearAll()
        seeder.seed()
    }

    override suspend fun switchUser(userId: String) {
        store.setUser(userId)
        notifications.flushQueued(userId)
    }

    override suspend fun advanceClock(ms: Long) {
        clock.advanceBy(ms)
        notifications.fireDueReminders()
    }

    override suspend fun resetClock() { clock.setOffset(0) }

    override suspend fun jumpToOneHourBeforeNextBooking(): Boolean {
        val next = nextBooking() ?: return false
        clock.setOffset(next.startAt - TimeUtils.REMINDER_BEFORE_MS - System.currentTimeMillis())
        notifications.fireDueReminders()
        return true
    }

    override suspend fun jumpToThirtyMinAfterNextStart(): Boolean {
        val next = nextBooking() ?: return false
        clock.setOffset(next.startAt + TimeUtils.NO_SHOW_AFTER_MS + TimeUtils.MINUTE_MS - System.currentTimeMillis())
        return true
    }

    /** Next CONFIRMED booking of the active user (as player or as owner), else any. */
    private suspend fun nextBooking() = store.current().userId?.let { uid ->
        db.bookings().nextUpcomingForPlayer(uid, clock.now())
            ?: db.courts().firstOwnedBy(uid)?.let { db.bookings().nextUpcomingForCourt(it.id, clock.now()) }
    } ?: db.bookings().nextUpcoming(clock.now())

    override suspend fun setSimulateNetworkError(enabled: Boolean) { store.setSimulateNetworkError(enabled) }

    override suspend fun setAutoApprove(enabled: Boolean) { store.setAutoApprove(enabled) }

    override suspend fun sendTestNotification() {
        notifier.show(texts.get(R.string.notif_test_title), texts.get(R.string.notif_test_body), Notifier.CH_BOOKINGS)
    }
}

package com.courtpulse.app.data.fake

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.annotation.StringRes
import androidx.room.withTransaction
import com.courtpulse.app.R
import com.courtpulse.app.core.AppClock
import com.courtpulse.app.core.BookingCodeGenerator
import com.courtpulse.app.core.CpException
import com.courtpulse.app.core.ErrorCode
import com.courtpulse.app.core.SettingsStore
import com.courtpulse.app.core.TimeUtils
import com.courtpulse.app.core.withLanguage
import com.courtpulse.app.data.db.AppDatabase
import com.courtpulse.app.data.db.BookingEntity
import com.courtpulse.app.data.db.ClosedSlotEntity
import com.courtpulse.app.data.db.EventLogEntity
import com.courtpulse.app.data.db.UserEntity
import com.courtpulse.app.domain.BookingStatus
import com.courtpulse.app.domain.Court
import com.courtpulse.app.domain.NotificationRepository
import com.courtpulse.app.domain.Slot
import com.courtpulse.app.domain.SlotState
import com.courtpulse.app.notifications.Notifier
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** Who is signed in on this device. */
@Singleton
class Session @Inject constructor(private val store: SettingsStore, private val db: AppDatabase) {
    val userId: Flow<String?> = store.settings.map { it.userId }.distinctUntilChanged()
    suspend fun userIdOrNull(): String? = store.current().userId
    suspend fun requireUserId(): String = userIdOrNull() ?: throw CpException(ErrorCode.NOT_SIGNED_IN)
    suspend fun requireUser(): UserEntity = db.users().get(requireUserId()) ?: throw CpException(ErrorCode.NOT_SIGNED_IN)

    /** One role per account: a court owner is never a player. */
    suspend fun requirePlayer(): UserEntity = requireUser().also { if (it.isOwner) throw CpException(ErrorCode.OWNER_ACCOUNT) }
}

/** Localized strings for notifications, in the language currently chosen in the app. */
@Singleton
class Texts @Inject constructor(
    @ApplicationContext private val context: Context,
    private val store: SettingsStore,
) {
    suspend fun lang() = store.current().language
    suspend fun get(@StringRes id: Int, vararg args: Any): String =
        context.withLanguage(lang()).getString(id, *args)
}

/**
 * The atomic booking step. Double-booking is impossible because:
 *  1. everything runs in ONE Room transaction (check → generate unique code → insert), and
 *  2. even if the check were skipped, the UNIQUE(courtId,date,slotId,activeLock) index aborts the insert.
 */
class BookingEngine(
    private val db: AppDatabase,
    private val codes: BookingCodeGenerator = BookingCodeGenerator(),
) {
    suspend fun book(
        courtId: Long, playerId: String, date: LocalDate, slotId: Int, startAt: Long, price: Int, now: Long,
    ): Long = try {
        db.withTransaction {
            if (db.bookings().findActive(courtId, date.toString(), slotId) != null) {
                throw CpException(ErrorCode.SLOT_TAKEN)
            }
            val code = codes.generate { db.bookings().codeExists(it) }
            db.bookings().insert(
                BookingEntity(
                    code = code, courtId = courtId, playerId = playerId, date = date.toString(),
                    slotId = slotId, startAt = startAt, price = price,
                    status = BookingStatus.CONFIRMED.name, activeLock = 1, createdAt = now,
                ),
            )
        }
    } catch (e: SQLiteConstraintException) {
        throw CpException(ErrorCode.SLOT_TAKEN)
    }
}

/** Strike → warning (1/3, 2/3) or ban (3/3). Objection accepted → ban lifted if strikes < 3. */
@Singleton
class StrikePolicy @Inject constructor(
    private val db: AppDatabase,
    private val clock: AppClock,
    private val notifications: NotificationRepository,
    private val texts: Texts,
) {
    suspend fun afterStrike(playerId: String) {
        val strikes = db.noShows().activeStrikes(playerId)
        val user = db.users().get(playerId) ?: return
        if (strikes >= TimeUtils.MAX_STRIKES) {
            db.users().update(user.copy(bannedUntil = clock.now() + TimeUtils.BAN_DURATION_MS))
            db.noShows().log(EventLogEntity(userId = playerId, bookingId = null, type = "BANNED", details = "$strikes", at = clock.now()))
            notifications.notifyUser(
                playerId, texts.get(R.string.notif_banned_title), texts.get(R.string.notif_banned_body), Notifier.CH_NO_SHOW,
            )
        } else {
            notifications.notifyUser(
                playerId, texts.get(R.string.notif_warning_title),
                texts.get(R.string.notif_warning_body, strikes, TimeUtils.MAX_STRIKES), Notifier.CH_NO_SHOW,
            )
        }
    }

    suspend fun afterStrikeRemoved(playerId: String) {
        val strikes = db.noShows().activeStrikes(playerId)
        val user = db.users().get(playerId) ?: return
        if (user.bannedUntil != null && strikes < TimeUtils.MAX_STRIKES) {
            db.users().update(user.copy(bannedUntil = null))
            db.noShows().log(EventLogEntity(userId = playerId, bookingId = null, type = "UNBANNED", details = "$strikes", at = clock.now()))
        }
    }
}

/** Emits the app clock now, every 30 s and whenever Dev Tools moves the clock. */
@OptIn(ExperimentalCoroutinesApi::class)
fun nowTicker(clock: AppClock): Flow<Long> = clock.offset.flatMapLatest {
    flow {
        while (true) {
            emit(clock.now())
            delay(30_000)
        }
    }
}

fun buildSlots(
    court: Court,
    date: LocalDate,
    active: List<BookingEntity>,
    closed: List<ClosedSlotEntity>,
    now: Long,
): List<Slot> {
    val dayClosed = closed.any { it.slotId == -1 }
    val closedIds = closed.map { it.slotId }.toSet()
    val byId = active.associateBy { it.slotId }
    return court.slotIds.map { id ->
        val start = TimeUtils.slotStart(date, id)
        val b = byId[id]
        val manual = dayClosed || id in closedIds
        val state = when {
            b != null -> SlotState.BOOKED
            start <= now -> SlotState.PAST
            manual -> SlotState.CLOSED
            else -> SlotState.AVAILABLE
        }
        Slot(court.id, date, id, start, state, b?.code, manual)
    }
}

fun isValidEmail(email: String): Boolean =
    Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$").matches(email.trim())

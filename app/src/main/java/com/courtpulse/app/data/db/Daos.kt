package com.courtpulse.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: UserEntity)

    @Update
    suspend fun update(user: UserEntity)

    @Query("SELECT * FROM users WHERE id = :id")
    suspend fun get(id: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id")
    fun observe(id: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE lower(email) = lower(:email)")
    suspend fun byEmail(email: String): UserEntity?

    @Query("SELECT * FROM users ORDER BY createdAt")
    fun observeAll(): Flow<List<UserEntity>>

    @Query("SELECT COUNT(*) FROM users")
    suspend fun count(): Int
}

@Dao
interface OtpDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(otp: OtpEntity)

    @Query("SELECT * FROM otp_codes WHERE email = :email AND purpose = :purpose")
    suspend fun get(email: String, purpose: String): OtpEntity?

    @Query("DELETE FROM otp_codes WHERE email = :email AND purpose = :purpose")
    suspend fun delete(email: String, purpose: String)

    @Query("DELETE FROM otp_codes WHERE expiresAt <= :now")
    suspend fun deleteExpired(now: Long)
}

@Dao
interface CourtDao {
    @Insert
    suspend fun insert(court: CourtEntity): Long

    @Update
    suspend fun update(court: CourtEntity)

    @Query("SELECT * FROM courts WHERE id = :id")
    suspend fun get(id: Long): CourtEntity?

    @Query("SELECT * FROM courts WHERE id = :id")
    fun observe(id: Long): Flow<CourtEntity?>

    @Query("SELECT * FROM courts ORDER BY id")
    fun observeAll(): Flow<List<CourtEntity>>

    @Query("SELECT * FROM courts WHERE ownerId = :ownerId ORDER BY id LIMIT 1")
    fun observeFirstOwnedBy(ownerId: String): Flow<CourtEntity?>

    @Query("SELECT * FROM courts WHERE ownerId = :ownerId ORDER BY id LIMIT 1")
    suspend fun firstOwnedBy(ownerId: String): CourtEntity?

    @Query("SELECT c.* FROM courts c INNER JOIN favorites f ON f.courtId = c.id WHERE f.userId = :userId ORDER BY f.createdAt DESC")
    fun observeFavorites(userId: String): Flow<List<CourtEntity>>

    @Query("SELECT courtId FROM favorites WHERE userId = :userId")
    fun observeFavoriteIds(userId: String): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addFavorite(f: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE userId = :userId AND courtId = :courtId")
    suspend fun removeFavorite(userId: String, courtId: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun closeSlot(slot: ClosedSlotEntity)

    @Query("DELETE FROM closed_slots WHERE courtId = :courtId AND date = :date AND slotId = :slotId")
    suspend fun openSlot(courtId: Long, date: String, slotId: Int)

    @Query("DELETE FROM closed_slots WHERE courtId = :courtId AND date = :date")
    suspend fun openDay(courtId: Long, date: String)

    @Query("SELECT COUNT(*) FROM closed_slots WHERE courtId = :courtId AND date = :date AND (slotId = :slotId OR slotId = -1)")
    suspend fun isClosed(courtId: Long, date: String, slotId: Int): Int

    @Query("SELECT * FROM closed_slots WHERE courtId = :courtId AND date = :date")
    fun observeClosed(courtId: Long, date: String): Flow<List<ClosedSlotEntity>>

    @Query("SELECT * FROM closed_slots WHERE date IN (:dates)")
    fun observeClosedOnDates(dates: List<String>): Flow<List<ClosedSlotEntity>>
}

@Dao
interface BookingDao {
    /** ABORT: a second active booking for the same slot throws SQLiteConstraintException. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(b: BookingEntity): Long

    @Update
    suspend fun update(b: BookingEntity)

    @Query("SELECT * FROM bookings WHERE id = :id")
    suspend fun get(id: Long): BookingEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM bookings WHERE code = :code)")
    suspend fun codeExists(code: String): Boolean

    @Query("SELECT * FROM bookings WHERE courtId = :courtId AND date = :date AND slotId = :slotId AND activeLock IS NOT NULL LIMIT 1")
    suspend fun findActive(courtId: Long, date: String, slotId: Int): BookingEntity?

    @Query("SELECT * FROM bookings WHERE courtId = :courtId AND date = :date AND activeLock IS NOT NULL")
    fun observeActiveForDay(courtId: Long, date: String): Flow<List<BookingEntity>>

    @Query("SELECT * FROM bookings WHERE date IN (:dates) AND activeLock IS NOT NULL")
    fun observeActiveOnDates(dates: List<String>): Flow<List<BookingEntity>>

    @Transaction
    @Query("SELECT * FROM bookings WHERE id = :id")
    fun observeFull(id: Long): Flow<BookingFull?>

    @Transaction
    @Query("SELECT * FROM bookings WHERE id = :id")
    suspend fun getFull(id: Long): BookingFull?

    @Transaction
    @Query("SELECT * FROM bookings WHERE playerId = :playerId ORDER BY startAt")
    fun observeFullForPlayer(playerId: String): Flow<List<BookingFull>>

    @Transaction
    @Query("SELECT * FROM bookings WHERE courtId = :courtId ORDER BY startAt")
    fun observeFullForCourt(courtId: Long): Flow<List<BookingFull>>

    @Transaction

    @Query("SELECT * FROM bookings WHERE status = 'CONFIRMED' AND reminderSent = 0 AND startAt > :now AND startAt <= :until")
    suspend fun dueReminders(now: Long, until: Long): List<BookingEntity>

    @Query("SELECT * FROM bookings WHERE status = 'CONFIRMED' AND startAt > :now ORDER BY startAt LIMIT 1")
    suspend fun nextUpcoming(now: Long): BookingEntity?

    @Query("SELECT * FROM bookings WHERE status = 'CONFIRMED' AND courtId = :courtId AND startAt > :now ORDER BY startAt LIMIT 1")
    suspend fun nextUpcomingForCourt(courtId: Long, now: Long): BookingEntity?

    @Query("SELECT * FROM bookings WHERE status = 'CONFIRMED' AND playerId = :playerId AND startAt > :now ORDER BY startAt LIMIT 1")
    suspend fun nextUpcomingForPlayer(playerId: String, now: Long): BookingEntity?

    /** CONFIRMED bookings of a player that have not ended yet. */
    @Query("SELECT * FROM bookings WHERE status = 'CONFIRMED' AND playerId = :playerId AND startAt + 3600000 > :now")
    suspend fun activeUpcomingForPlayer(playerId: String, now: Long): List<BookingEntity>

    @Query("SELECT COUNT(*) FROM bookings")
    suspend fun count(): Int
}

@Dao
interface NoShowDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(r: NoShowReportEntity): Long

    @Update
    suspend fun update(r: NoShowReportEntity)

    @Query("SELECT * FROM no_show_reports WHERE id = :id")
    suspend fun get(id: Long): NoShowReportEntity?

    @Query("SELECT * FROM no_show_reports WHERE bookingId = :bookingId")
    suspend fun forBooking(bookingId: Long): NoShowReportEntity?

    @Query("SELECT COUNT(*) FROM no_show_reports WHERE playerId = :playerId AND status IN ('ACTIVE','OBJECTION_PENDING','OBJECTION_REJECTED')")
    suspend fun activeStrikes(playerId: String): Int

    @Query("SELECT COUNT(*) FROM no_show_reports WHERE playerId = :playerId AND status IN ('ACTIVE','OBJECTION_PENDING','OBJECTION_REJECTED')")
    fun observeActiveStrikes(playerId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM no_show_reports WHERE courtId = :courtId AND status = 'OBJECTION_PENDING'")
    fun observePendingObjections(courtId: Long): Flow<Int>

    @Query("SELECT * FROM event_log WHERE bookingId = :bookingId ORDER BY at")
    fun observeLog(bookingId: Long): Flow<List<EventLogEntity>>

    @Insert
    suspend fun log(e: EventLogEntity)
}

@Dao
interface MiscDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRating(r: RatingEntity): Long

    @Query("SELECT * FROM ratings WHERE courtId = :courtId ORDER BY createdAt DESC")
    fun observeRatings(courtId: Long): Flow<List<RatingEntity>>

    @Insert
    suspend fun insertApplication(a: OwnerApplicationEntity): Long

    @Update
    suspend fun updateApplication(a: OwnerApplicationEntity)

    @Query("SELECT * FROM owner_applications WHERE id = :id")
    suspend fun getApplication(id: Long): OwnerApplicationEntity?

    @Query("SELECT * FROM owner_applications WHERE userId = :userId ORDER BY createdAt DESC LIMIT 1")
    fun observeLatestApplication(userId: String): Flow<OwnerApplicationEntity?>

    @Query("SELECT * FROM owner_applications WHERE userId = :userId ORDER BY createdAt DESC LIMIT 1")
    suspend fun latestApplication(userId: String): OwnerApplicationEntity?

    @Query("SELECT * FROM owner_applications WHERE status = 'PENDING' ORDER BY createdAt")
    fun observePendingApplications(): Flow<List<OwnerApplicationEntity>>

    @Insert
    suspend fun queueNotification(n: QueuedNotificationEntity): Long

    @Query("SELECT * FROM queued_notifications WHERE userId = :userId AND delivered = 0 ORDER BY createdAt")
    suspend fun undelivered(userId: String): List<QueuedNotificationEntity>

    @Query("UPDATE queued_notifications SET delivered = 1 WHERE userId = :userId")
    suspend fun markDelivered(userId: String)

    @Query("UPDATE queued_notifications SET delivered = 1 WHERE id IN (:ids)")
    suspend fun markDeliveredIds(ids: List<Long>)

    @Query("SELECT COUNT(*) FROM queued_notifications WHERE userId = :userId AND delivered = 0")
    fun observeQueuedCount(userId: String): Flow<Int>
}

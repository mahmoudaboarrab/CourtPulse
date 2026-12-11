package com.courtpulse.app.data.db

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "users", indices = [Index(value = ["email"], unique = true)])
data class UserEntity(
    @PrimaryKey val id: String,
    val name: String,
    val email: String,
    val phone: String?,
    val isOwner: Boolean,
    val isAdmin: Boolean,
    /** Epoch millis until which the account is banned (3 no-shows), null = not banned. */
    val bannedUntil: Long?,
    val createdAt: Long,
    /** PBKDF2 hash (see PasswordHasher); null = Google-only account or a pre-v3 account without a password yet. */
    val passwordHash: String? = null,
    /**
     * Set by the e-mail OTP, Google sign-in or a password reset. DB default 1: pre-v3 accounts
     * signed in through an e-mailed code, so their address is already proven.
     */
    @ColumnInfo(defaultValue = "1") val emailVerified: Boolean = false,
    /** Profile picture (content:// URI with a persisted read grant), null = initials. */
    val avatarUri: String? = null,
    /** The optional "add a photo" step after the first sign-in was saved or skipped. DB default 1 for pre-v3 accounts. */
    @ColumnInfo(defaultValue = "1") val avatarPromptDone: Boolean = false,
)

/** E-mail codes of the fake backend (OtpManager), kept across app restarts. One row per (e-mail, purpose). */
@Entity(tableName = "otp_codes", primaryKeys = ["email", "purpose"])
data class OtpEntity(
    /** Normalized (trimmed, lower-case) e-mail. */
    val email: String,
    /** [com.courtpulse.app.domain.OtpPurpose] name. */
    val purpose: String,
    /** The 6-digit code; blank once burned by too many wrong attempts. */
    val code: String,
    val issuedAt: Long,
    val expiresAt: Long,
    val failedAttempts: Int,
)

@Entity(tableName = "courts", indices = [Index("ownerId")])
data class CourtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerId: String?,
    val name: String,
    val nameEn: String,
    /** [com.courtpulse.app.domain.Area] name. */
    val area: String,
    val address: String,
    val addressEn: String,
    val lat: Double,
    val lng: Double,
    val phone: String,
    /** [com.courtpulse.app.domain.Surface] name. */
    val surface: String,
    /** Players per side: 5, 7 or 11. */
    val format: Int,
    val pricePerHour: Int,
    /** First bookable hour (0..23). */
    val openHour: Int,
    /** Exclusive end hour; values > 24 mean after midnight (26 = 02:00). */
    val closeHour: Int,
    val hasLight: Boolean,
    val hasShower: Boolean,
    val hasParking: Boolean,
    val hasCafeteria: Boolean,
    /** '|' separated photo refs: bundled drawable names (court_1_2) or content:// URIs. */
    val photos: String,
    val ratingSum: Int,
    val ratingCount: Int,
    val workingHoursText: String?,
)

/**
 * Double-booking prevention lives HERE, in the database:
 * UNIQUE (courtId, date, slotId, activeLock). `activeLock` is 1 for every active booking
 * (CONFIRMED / ATTENDED / NO_SHOW) and NULL for CANCELLED ones. SQLite treats NULLs as distinct,
 * so cancelled rows never block a slot while two active rows for the same slot are impossible.
 */
@Entity(
    tableName = "bookings",
    indices = [
        Index(value = ["code"], unique = true),
        Index(value = ["courtId", "date", "slotId", "activeLock"], unique = true),
        Index("playerId"),
    ],
)
data class BookingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val courtId: Long,
    val playerId: String,
    /** ISO date of the operating day (yyyy-MM-dd). */
    val date: String,
    /** Slot id = start hour of the operating day (may be 24/25 for after-midnight slots). */
    val slotId: Int,
    val startAt: Long,
    val price: Int,
    /** [com.courtpulse.app.domain.BookingStatus] name. */
    val status: String,
    val activeLock: Int?,
    val createdAt: Long,
    val arrivedAt: Long? = null,
    val confirmedAt: Long? = null,
    val cancelledAt: Long? = null,
    val reminderSent: Boolean = false,
)

/** A manually closed slot. slotId = -1 closes the whole day. */
@Entity(tableName = "closed_slots", primaryKeys = ["courtId", "date", "slotId"])
data class ClosedSlotEntity(
    val courtId: Long,
    val date: String,
    val slotId: Int,
)

@Entity(tableName = "no_show_reports", indices = [Index(value = ["bookingId"], unique = true), Index("playerId")])
data class NoShowReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookingId: Long,
    val courtId: Long,
    val playerId: String,
    val ownerId: String?,
    val note: String?,
    val createdAt: Long,
    /** [com.courtpulse.app.domain.ReportStatus] name. */
    val status: String,
    val strikeNumber: Int,
    val objectionNote: String? = null,
    val objectionAt: Long? = null,
    val repliedAt: Long? = null,
)

@Entity(tableName = "ratings", indices = [Index(value = ["bookingId"], unique = true), Index("courtId")])
data class RatingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookingId: Long,
    val courtId: Long,
    val playerId: String,
    val stars: Int,
    val comment: String?,
    val createdAt: Long,
)

@Entity(tableName = "favorites", primaryKeys = ["userId", "courtId"])
data class FavoriteEntity(
    val userId: String,
    val courtId: Long,
    val createdAt: Long,
)

@Entity(tableName = "owner_applications", indices = [Index("userId")])
data class OwnerApplicationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String,
    val courtName: String,
    val address: String,
    val mapsLink: String,
    val phone: String,
    val surface: String,
    val pricePerHour: Int,
    val workingHours: String,
    val hasLight: Boolean,
    val hasShower: Boolean,
    val hasParking: Boolean,
    val hasCafeteria: Boolean,
    val photos: String,
    /** [com.courtpulse.app.domain.ApplicationStatus] name. */
    val status: String,
    val rejectReason: String?,
    val createdAt: Long,
    val decidedAt: Long?,
    val courtId: Long?,
)

/** Push notifications addressed to a user who is not the active one on this device. */
@Entity(tableName = "queued_notifications", indices = [Index("userId")])
data class QueuedNotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String,
    val title: String,
    val body: String,
    val channel: String,
    val createdAt: Long,
    val delivered: Boolean,
)

/** Audit log: every no-show report, objection and reply (date + reason + owner reply). */
@Entity(tableName = "event_log", indices = [Index("bookingId"), Index("userId")])
data class EventLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String?,
    val bookingId: Long?,
    val type: String,
    val details: String?,
    val at: Long,
)

/** Booking joined with everything the UI needs. */
data class BookingFull(
    @Embedded val booking: BookingEntity,
    @Relation(parentColumn = "courtId", entityColumn = "id") val court: CourtEntity,
    @Relation(parentColumn = "playerId", entityColumn = "id") val player: UserEntity?,
    @Relation(parentColumn = "id", entityColumn = "bookingId") val report: NoShowReportEntity?,
    @Relation(parentColumn = "id", entityColumn = "bookingId") val rating: RatingEntity?,
)

package com.courtpulse.app.data.db

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.DeleteColumn
import androidx.room.RoomDatabase
import androidx.room.migration.AutoMigrationSpec

@Database(
    entities = [
        UserEntity::class,
        CourtEntity::class,
        BookingEntity::class,
        ClosedSlotEntity::class,
        NoShowReportEntity::class,
        RatingEntity::class,
        FavoriteEntity::class,
        OwnerApplicationEntity::class,
        QueuedNotificationEntity::class,
        EventLogEntity::class,
        OtpEntity::class,
    ],
    version = 4,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2, spec = AppDatabase.DropCourtCancellationPolicy::class),
        // v3: e-mail + password auth (users.passwordHash, emailVerified, avatarUri, avatarPromptDone).
        AutoMigration(from = 2, to = 3),
        // v4: e-mail codes are saved (otp_codes), so closing the app doesn't lose a pending code.
        AutoMigration(from = 3, to = 4),
    ],
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun users(): UserDao
    abstract fun courts(): CourtDao
    abstract fun bookings(): BookingDao
    abstract fun noShows(): NoShowDao
    abstract fun misc(): MiscDao
    abstract fun otps(): OtpDao

    /**
     * v2: owners can no longer customise the cancellation policy, every court shows the app default.
     * Dropping the column also removes any old custom policy texts.
     */
    @DeleteColumn(tableName = "courts", columnName = "cancellationPolicy")
    class DropCourtCancellationPolicy : AutoMigrationSpec

    companion object {
        const val NAME = "courtpulse.db"
    }
}

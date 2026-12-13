package com.courtpulse.app.data.db

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.DeleteColumn
import androidx.room.RoomDatabase
import androidx.room.migration.AutoMigrationSpec
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserEntity::class,
        CourtEntity::class,
        BookingEntity::class,
        ClosedSlotEntity::class,
        NoShowReportEntity::class,
        RatingEntity::class,
        FavoriteEntity::class,
        QueuedNotificationEntity::class,
        EventLogEntity::class,
        OtpEntity::class,
    ],
    // v5: manual MIGRATION_4_5 below (the owner-application flow was removed).
    // v6: manual MIGRATION_5_6 below (courts.deletedAt: an owner can delete one of several courts).
    version = 6,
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

        /**
         * v5: "سجّل ملعبك" no longer goes through an application + admin approval.
         * Nothing is deleted: approved applications already became rows in `courts`, and the old
         * application rows are kept, renamed to an archive table the app no longer reads.
         * Users, courts, bookings, reports, ratings, favorites and logs are untouched.
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `owner_applications` RENAME TO `archived_owner_applications`")
            }
        }

        /**
         * v6: owners can have several courts and delete one. A delete is soft (courts.deletedAt), so the
         * players' booking history, ratings and reports that point at the court keep working.
         * Existing rows get NULL = not deleted; nothing else changes.
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `courts` ADD COLUMN `deletedAt` INTEGER")
            }
        }

        val MIGRATIONS = arrayOf(MIGRATION_4_5, MIGRATION_5_6)
    }
}

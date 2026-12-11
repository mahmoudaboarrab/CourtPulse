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
    ],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2, spec = AppDatabase.DropCourtCancellationPolicy::class)],
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun users(): UserDao
    abstract fun courts(): CourtDao
    abstract fun bookings(): BookingDao
    abstract fun noShows(): NoShowDao
    abstract fun misc(): MiscDao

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

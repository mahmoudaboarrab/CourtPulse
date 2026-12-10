package com.courtpulse.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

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
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun users(): UserDao
    abstract fun courts(): CourtDao
    abstract fun bookings(): BookingDao
    abstract fun noShows(): NoShowDao
    abstract fun misc(): MiscDao

    companion object {
        const val NAME = "courtpulse.db"
    }
}

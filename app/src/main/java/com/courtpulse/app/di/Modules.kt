package com.courtpulse.app.di

import android.content.Context
import androidx.room.Room
import androidx.work.WorkManager
import com.courtpulse.app.core.AppClock
import com.courtpulse.app.core.DevClock
import com.courtpulse.app.data.db.AppDatabase
import com.courtpulse.app.data.fake.BookingEngine
import com.courtpulse.app.data.fake.FakeAdminRepository
import com.courtpulse.app.data.fake.FakeApplicationRepository
import com.courtpulse.app.data.fake.FakeAuthRepository
import com.courtpulse.app.data.fake.FakeBookingRepository
import com.courtpulse.app.data.fake.FakeCourtRepository
import com.courtpulse.app.data.fake.FakeDevRepository
import com.courtpulse.app.data.fake.FakeNoShowRepository
import com.courtpulse.app.data.fake.FakeNotificationRepository
import com.courtpulse.app.data.fake.FakeOwnerRepository
import com.courtpulse.app.data.fake.FakeRatingRepository
import com.courtpulse.app.data.fake.FakeSettingsRepository
import com.courtpulse.app.domain.AdminRepository
import com.courtpulse.app.domain.ApplicationRepository
import com.courtpulse.app.domain.AuthRepository
import com.courtpulse.app.domain.BookingRepository
import com.courtpulse.app.domain.CourtRepository
import com.courtpulse.app.domain.DevRepository
import com.courtpulse.app.domain.NoShowRepository
import com.courtpulse.app.domain.NotificationRepository
import com.courtpulse.app.domain.OwnerRepository
import com.courtpulse.app.domain.RatingRepository
import com.courtpulse.app.domain.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AppScope

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME).build()

    @Provides
    @Singleton
    @AppScope
    fun appScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Provides
    fun workManager(@ApplicationContext context: Context): WorkManager = WorkManager.getInstance(context)

    @Provides
    @Singleton
    fun bookingEngine(db: AppDatabase): BookingEngine = BookingEngine(db)
}

/**
 * THE switch between fake and real backend.
 * To go live: write Retrofit/Firebase implementations of these interfaces and bind them here instead.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class BackendModule {
    @Binds abstract fun clock(impl: DevClock): AppClock
    @Binds abstract fun settings(impl: FakeSettingsRepository): SettingsRepository
    @Binds abstract fun auth(impl: FakeAuthRepository): AuthRepository
    @Binds abstract fun courts(impl: FakeCourtRepository): CourtRepository
    @Binds abstract fun bookings(impl: FakeBookingRepository): BookingRepository
    @Binds abstract fun owner(impl: FakeOwnerRepository): OwnerRepository
    @Binds abstract fun noShow(impl: FakeNoShowRepository): NoShowRepository
    @Binds abstract fun ratings(impl: FakeRatingRepository): RatingRepository
    @Binds abstract fun applications(impl: FakeApplicationRepository): ApplicationRepository
    @Binds abstract fun admin(impl: FakeAdminRepository): AdminRepository
    @Binds abstract fun notifications(impl: FakeNotificationRepository): NotificationRepository
    @Binds abstract fun dev(impl: FakeDevRepository): DevRepository
}

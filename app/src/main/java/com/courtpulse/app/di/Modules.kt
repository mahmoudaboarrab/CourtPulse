package com.courtpulse.app.di

import android.content.Context
import androidx.work.WorkManager
import com.courtpulse.app.core.AppClock
import com.courtpulse.app.core.SystemAppClock
import com.courtpulse.app.data.LocalSettingsRepository
import com.courtpulse.app.data.remote.RemoteAuthRepository
import com.courtpulse.app.data.remote.RemoteBookingRepository
import com.courtpulse.app.data.remote.RemoteCourtRepository
import com.courtpulse.app.data.remote.RemoteOwnerRepository
import com.courtpulse.app.domain.AuthRepository
import com.courtpulse.app.domain.BookingRepository
import com.courtpulse.app.domain.CourtRepository
import com.courtpulse.app.domain.OwnerRepository
import com.courtpulse.app.domain.ReminderScheduler
import com.courtpulse.app.domain.SettingsRepository
import com.courtpulse.app.notifications.WorkManagerReminderScheduler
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
    @AppScope
    fun appScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Provides
    fun workManager(@ApplicationContext context: Context): WorkManager = WorkManager.getInstance(context)
}

/**
 * Binds every repository interface to its implementation.
 * Everything talks to the Laravel backend (see data/remote); the Retrofit/OkHttp/Json setup lives in NetworkModule.
 * The only thing stored on the device is the language/terms flag ([LocalSettingsRepository]) and the encrypted token.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class BackendModule {
    @Binds abstract fun clock(impl: SystemAppClock): AppClock
    @Binds abstract fun settings(impl: LocalSettingsRepository): SettingsRepository
    @Binds abstract fun auth(impl: RemoteAuthRepository): AuthRepository
    @Binds abstract fun courts(impl: RemoteCourtRepository): CourtRepository
    @Binds abstract fun bookings(impl: RemoteBookingRepository): BookingRepository
    @Binds abstract fun owner(impl: RemoteOwnerRepository): OwnerRepository
    @Binds abstract fun reminders(impl: WorkManagerReminderScheduler): ReminderScheduler
}

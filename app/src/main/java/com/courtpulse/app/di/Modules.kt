package com.courtpulse.app.di

import android.content.Context
import androidx.room.Room
import androidx.work.WorkManager
import com.courtpulse.app.core.AppClock
import com.courtpulse.app.core.DevClock
import com.courtpulse.app.data.auth.AuthEngine
import com.courtpulse.app.data.auth.EmailSender
import com.courtpulse.app.data.auth.LocalOtpGateway
import com.courtpulse.app.data.auth.LogcatEmailSender
import com.courtpulse.app.data.auth.NotConnectedOtpTransport
import com.courtpulse.app.data.auth.OtpGateway
import com.courtpulse.app.data.auth.OtpManager
import com.courtpulse.app.data.auth.RemoteOtpGateway
import com.courtpulse.app.data.auth.RoomAuthUserStore
import com.courtpulse.app.data.auth.RoomOtpStore
import com.courtpulse.app.data.db.AppDatabase
import com.courtpulse.app.data.fake.BookingEngine
import com.courtpulse.app.data.fake.FakeAuthRepository
import com.courtpulse.app.data.fake.FakeBookingRepository
import com.courtpulse.app.data.fake.FakeCourtRepository
import com.courtpulse.app.data.fake.FakeDevRepository
import com.courtpulse.app.data.fake.FakeNoShowRepository
import com.courtpulse.app.data.fake.FakeNotificationRepository
import com.courtpulse.app.data.fake.FakeOwnerRepository
import com.courtpulse.app.data.fake.FakeRatingRepository
import com.courtpulse.app.data.fake.FakeSettingsRepository
import com.courtpulse.app.data.storage.AndroidSharedStorage
import com.courtpulse.app.data.storage.SharedStorage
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
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME)
            .addMigrations(*AppDatabase.MIGRATIONS)
            .build()

    @Provides
    @Singleton
    @AppScope
    fun appScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Provides
    fun workManager(@ApplicationContext context: Context): WorkManager = WorkManager.getInstance(context)

    @Provides
    @Singleton
    fun bookingEngine(db: AppDatabase): BookingEngine = BookingEngine(db)

    /**
     * E-mail codes are saved in Room (survive app restarts) and run on the app clock,
     * so Dev Tools can fast-forward past the 10-minute expiry.
     */
    @Provides
    @Singleton
    fun otpManager(db: AppDatabase, clock: AppClock): OtpManager = OtpManager(RoomOtpStore(db.otps()), clock::now)

    /**
     * THE OTP switch. false = LocalOtpGateway (current behaviour, default).
     * true = RemoteOtpGateway: only after data/auth/OtpApi.kt has the real backend shape and Phase 6
     * provides an HTTP OtpTransport (today NotConnectedOtpTransport fails every call with NETWORK).
     */
    const val USE_REMOTE_OTP = false

    @Provides
    @Singleton
    fun otpGateway(otps: OtpManager, mail: EmailSender): OtpGateway =
        if (USE_REMOTE_OTP) RemoteOtpGateway(NotConnectedOtpTransport) else LocalOtpGateway(otps, mail)

    @Provides
    @Singleton
    fun authEngine(db: AppDatabase, otp: OtpGateway, clock: AppClock): AuthEngine =
        AuthEngine(RoomAuthUserStore(db.users()), otp, clock::now)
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
    /** Fake mailer: prints the code to logcat (tag CourtPulseMail). Bind a real EmailSender here to send e-mails. */
    @Binds abstract fun email(impl: LogcatEmailSender): EmailSender
    @Binds abstract fun courts(impl: FakeCourtRepository): CourtRepository
    @Binds abstract fun bookings(impl: FakeBookingRepository): BookingRepository
    @Binds abstract fun owner(impl: FakeOwnerRepository): OwnerRepository
    @Binds abstract fun noShow(impl: FakeNoShowRepository): NoShowRepository
    @Binds abstract fun ratings(impl: FakeRatingRepository): RatingRepository
    @Binds abstract fun notifications(impl: FakeNotificationRepository): NotificationRepository
    @Binds abstract fun dev(impl: FakeDevRepository): DevRepository
    /** Receipt images + the editable data file in shared storage (MediaStore). Device-only, not a backend. */
    @Binds abstract fun sharedStorage(impl: AndroidSharedStorage): SharedStorage
}

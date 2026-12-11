package com.courtpulse.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.courtpulse.app.core.SettingsStore
import com.courtpulse.app.data.auth.OtpManager
import com.courtpulse.app.data.fake.DatabaseSeeder
import com.courtpulse.app.notifications.Notifier
import com.courtpulse.app.notifications.ReminderWorker
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@HiltAndroidApp
class CourtPulseApp : Application(), Configuration.Provider {
    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var seeder: DatabaseSeeder
    @Inject lateinit var notifier: Notifier
    @Inject lateinit var settings: SettingsStore
    @Inject lateinit var otps: OtpManager

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            seeder.ensureSeeded()
            // Saved e-mail codes survive restarts; drop the ones that expired while the app was closed.
            otps.purgeExpired()
            notifier.createChannels(settings.current().language)
        }
        // Safety net for the 1-hour reminders (each booking also schedules its own one-shot work).
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "reminders_safety_net",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<ReminderWorker>(15, TimeUnit.MINUTES).build(),
        )
    }
}

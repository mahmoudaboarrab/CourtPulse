package com.courtpulse.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.courtpulse.app.services.NotificationHelper
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * نقطة دخول التطبيق الرئيسية.
 * Hilt يحتاج Application Class معلّمة بـ @HiltAndroidApp لتوليد DI Container الأساسي.
 * تم تسجيلها في AndroidManifest.xml (android:name=".CourtPulseApp").
 *
 * Configuration.Provider: يسمح لـ WorkManager باستخدام HiltWorkerFactory تلقائيًا
 * (بدون أي تعديل في AndroidManifest.xml) لحقن Dependencies داخل ReminderWorker.
 */
@HiltAndroidApp
class CourtPulseApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
    }
}

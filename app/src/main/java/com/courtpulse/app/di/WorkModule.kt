package com.courtpulse.app.di

import android.content.Context
import androidx.work.WorkManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * يوفّر نسخة WorkManager الوحيدة (Singleton) عبر Hilt، تُستخدم في ReminderScheduler.
 * لا تُنشئ Module آخر يوفّر WorkManager لتجنّب تعارض Hilt.
 */
@Module
@InstallIn(SingletonComponent::class)
object WorkModule {

    @Provides
    @Singleton
    fun provideWorkManager(@ApplicationContext context: Context): WorkManager =
        WorkManager.getInstance(context)
}

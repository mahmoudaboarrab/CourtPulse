package com.courtpulse.app.notifications

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.courtpulse.app.core.AppClock
import com.courtpulse.app.core.TimeUtils
import com.courtpulse.app.domain.Booking
import com.courtpulse.app.domain.ReminderScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * "Your match is in 1 hour" notification, one WorkManager job per booking.
 * The app stores nothing: the job carries the court name and time range, and the bookings are re-read
 * from the server on every refresh, which schedules whatever is missing again.
 */
@Singleton
class WorkManagerReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val clock: AppClock,
) : ReminderScheduler {

    private val work get() = WorkManager.getInstance(context)

    override fun schedule(booking: Booking) {
        val delay = booking.startAt - TimeUtils.REMINDER_BEFORE_MS - clock.now()
        // Booked less than an hour ahead: "in 1 hour" would be wrong, so there is nothing to schedule.
        if (delay <= 0) return
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    ReminderWorker.KEY_COURT to booking.court.name,
                    ReminderWorker.KEY_RANGE to booking.timeRange,
                ),
            )
            .addTag(TAG_ALL)
            .build()
        // KEEP: a booking list refresh schedules the same booking again without resetting its timer.
        work.enqueueUniqueWork(workName(booking.id), ExistingWorkPolicy.KEEP, request)
    }

    override fun cancel(bookingId: Long) {
        work.cancelUniqueWork(workName(bookingId))
    }

    /** Sign-out: reminders of the previous account must not fire on the next one. */
    override fun cancelAll() {
        work.cancelAllWorkByTag(TAG_ALL)
    }

    private fun workName(bookingId: Long) = "reminder_$bookingId"

    private companion object {
        const val TAG_ALL = "booking_reminder"
    }
}

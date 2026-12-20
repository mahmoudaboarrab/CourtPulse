package com.courtpulse.app.data.remote

import com.courtpulse.app.core.AppClock
import com.courtpulse.app.core.CpException
import com.courtpulse.app.core.ErrorCode
import com.courtpulse.app.domain.Booking
import com.courtpulse.app.domain.BookingRepository
import com.courtpulse.app.domain.BookingStatus
import com.courtpulse.app.domain.ReminderScheduler
import com.courtpulse.app.domain.hhmm
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

/** Player bookings: POST bookings, GET bookings, GET bookings/{id}, POST bookings/{id}/cancel. */
@Singleton
class RemoteBookingRepository @Inject constructor(
    private val api: ApiService,
    private val errors: ApiErrors,
    private val clock: AppClock,
    private val reminders: ReminderScheduler,
) : BookingRepository {

    override suspend fun book(courtId: Long, date: LocalDate, start: LocalTime, end: LocalTime): Booking {
        val booking = errors.call {
            api.createBooking(
                BookingRequestDto(
                    fieldId = courtId,
                    date = date.toString(),
                    startTime = start.hhmm(),
                    endTime = end.hhmm(),
                ),
            ).data?.toDomain(clock.now()) ?: throw CpException(ErrorCode.UNEXPECTED_RESPONSE)
        }
        remind(booking)
        return booking
    }

    override suspend fun myBookings(): List<Booking> {
        val list = errors.call {
            val now = clock.now()
            fetchAllPages { page -> api.myBookings(page = page) }
                .map { it.toDomain(now) }
                .sortedByDescending { it.startAt }
        }
        // Unique work per booking id: scheduling the same booking again just replaces its job.
        list.forEach(::remind)
        return list
    }

    override suspend fun booking(bookingId: Long): Booking = errors.call {
        api.booking(bookingId).data?.toDomain(clock.now()) ?: throw CpException(ErrorCode.UNEXPECTED_RESPONSE)
    }

    override suspend fun cancel(bookingId: Long): Booking {
        val booking = errors.call {
            api.cancelBooking(bookingId).data?.toDomain(clock.now()) ?: throw CpException(ErrorCode.UNEXPECTED_RESPONSE)
        }
        reminders.cancel(bookingId)
        return booking
    }

    /** A reminder only makes sense for a booking the server has confirmed and that hasn't started yet. */
    private fun remind(booking: Booking) {
        if (booking.status == BookingStatus.CONFIRMED && booking.startAt > clock.now()) {
            reminders.schedule(booking)
        }
    }
}

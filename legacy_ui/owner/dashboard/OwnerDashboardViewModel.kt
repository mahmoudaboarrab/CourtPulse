package com.courtpulse.app.owner.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.courtpulse.app.data.model.Booking
import com.courtpulse.app.data.model.BookingStatus
import com.courtpulse.app.data.model.Field
import com.courtpulse.app.data.repository.OwnerBookingRepository
import com.courtpulse.app.data.repository.OwnerFieldRepository
import com.courtpulse.app.data.repository.toOwnerErrorMessage
import com.courtpulse.app.owner.common.UiState
import com.courtpulse.app.data.session.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import com.courtpulse.app.util.DateTimeUtils
import javax.inject.Inject

/**
 * شاشة: Owner Dashboard (owner/dashboard/)
 * يعرض: ملاعب المالك، إجمالي/حالي/مكتمل/ملغي الحجوزات، الإيرادات، حالة اعتماد الملعب،
 * وملخص الحجوزات القادمة. البيانات محصورة بـ ownerId الحالي فقط (عبر Repositories).
 */
data class OwnerDashboardSummary(
    val fields: List<Field>,
    val totalBookings: Int,
    val currentBookings: Int,
    val completedBookings: Int,
    val cancelledBookings: Int,
    val totalRevenue: Double,
    val upcomingBookings: List<Booking>
)

@HiltViewModel
class OwnerDashboardViewModel @Inject constructor(
    fieldRepository: OwnerFieldRepository,
    bookingRepository: OwnerBookingRepository,
    auth: SessionManager
) : ViewModel() {

    private val _state = MutableStateFlow<UiState<OwnerDashboardSummary>>(UiState.Loading)
    val state: StateFlow<UiState<OwnerDashboardSummary>> = _state

    init {
        val ownerId = auth.currentUserId
        if (ownerId == null) {
            _state.value = UiState.Error("يجب تسجيل الدخول أولًا")
        } else {
            combine(
                fieldRepository.observeOwnerFields(ownerId),
                bookingRepository.observeOwnerBookings(ownerId)
            ) { fields, bookings ->
                buildSummary(fields, bookings)
            }
                .onEach { summary -> _state.value = UiState.Success(summary) }
                .catch { e -> _state.value = UiState.Error(e.toOwnerErrorMessage()) }
                .launchIn(viewModelScope)
        }
    }

    private fun buildSummary(fields: List<Field>, bookings: List<Booking>): OwnerDashboardSummary {
        val completed = bookings.filter { it.status == BookingStatus.COMPLETED }
        val current = bookings.filter { it.status == BookingStatus.CONFIRMED }
        val cancelled = bookings.filter { it.status == BookingStatus.CANCELLED }
        val revenue = completed.filter { it.paymentConfirmed }.sumOf { it.amount }
        // إصلاح: "القادمة" كانت بتعرض حجوزات confirmed وقتها فات (الأمس مثلًا) لمجرد إن حالتها متقفلتش.
        val upcoming = current
            .filter { booking -> runCatching { !DateTimeUtils.isInPast(booking.date, booking.startTime) }.getOrDefault(false) }
            .sortedWith(compareBy({ it.date }, { it.startTime }))

        return OwnerDashboardSummary(
            fields = fields,
            totalBookings = bookings.size,
            currentBookings = current.size,
            completedBookings = completed.size,
            cancelledBookings = cancelled.size,
            totalRevenue = revenue,
            upcomingBookings = upcoming
        )
    }
}

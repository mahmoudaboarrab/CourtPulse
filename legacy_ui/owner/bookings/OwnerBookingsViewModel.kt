package com.courtpulse.app.owner.bookings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.courtpulse.app.data.model.Booking
import com.courtpulse.app.data.repository.OwnerBookingRepository
import com.courtpulse.app.data.repository.toOwnerErrorMessage
import com.courtpulse.app.owner.common.UiState
import com.courtpulse.app.data.session.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * شاشة: Owner Bookings (owner/bookings/)
 * متابعة حجوزات ملاعب المالك لحظيًا، بحث بكود الحجز، فلترة حسب الحالة/التاريخ،
 * تأكيد الدفع، تسجيل حضور/غياب، وعرض الاعتراضات.
 */
data class OwnerBookingsFilter(
    val statusFilter: String? = null,
    val dateFilter: String? = null,
    val searchCode: String = ""
)

@HiltViewModel
class OwnerBookingsViewModel @Inject constructor(
    private val bookingRepository: OwnerBookingRepository,
    private val auth: SessionManager
) : ViewModel() {

    private val ownerId: String? get() = auth.currentUserId

    private val _allBookings = MutableStateFlow<List<Booking>>(emptyList())
    private val _filter = MutableStateFlow(OwnerBookingsFilter())
    val filter: StateFlow<OwnerBookingsFilter> = _filter

    private val _listState = MutableStateFlow<UiState<List<Booking>>>(UiState.Loading)
    val listState: StateFlow<UiState<List<Booking>>> = _listState

    private val _actionState = MutableStateFlow<UiState<Unit>>(UiState.Empty)
    val actionState: StateFlow<UiState<Unit>> = _actionState

    init {
        val currentOwnerId = ownerId
        if (currentOwnerId == null) {
            _listState.value = UiState.Error("يجب تسجيل الدخول أولًا")
        } else {
            bookingRepository.observeOwnerBookings(currentOwnerId)
                .onEach { bookings ->
                    _allBookings.value = bookings
                    applyFilter()
                }
                .catch { e -> _listState.value = UiState.Error(e.toOwnerErrorMessage()) }
                .launchIn(viewModelScope)
        }
    }

    fun updateFilter(update: (OwnerBookingsFilter) -> OwnerBookingsFilter) {
        _filter.value = update(_filter.value)
        applyFilter()
    }

    private fun applyFilter() {
        val filterValue = _filter.value
        val filtered = _allBookings.value.filter { booking ->
            (filterValue.statusFilter == null || booking.status == filterValue.statusFilter) &&
                (filterValue.dateFilter == null || booking.date == filterValue.dateFilter) &&
                (filterValue.searchCode.isBlank() ||
                    booking.bookingCode.contains(filterValue.searchCode.trim(), ignoreCase = true))
        }
        _listState.value = if (filtered.isEmpty()) UiState.Empty else UiState.Success(filtered)
    }

    fun confirmPayment(bookingId: String) = runAction {
        bookingRepository.confirmPayment(bookingId)
    }

    fun markCompleted(bookingId: String) = runAction {
        bookingRepository.markCompleted(bookingId)
    }

    /** تسجيل حضور اللاعب (playerArrived) من شاشة الحجوزات مباشرة، دون تغيير status. */
    fun markPlayerArrived(bookingId: String) = runAction {
        bookingRepository.markPlayerArrived(bookingId)
    }

    /** تسجيل عدم الحضور السريع من نفس الشاشة (لا يستبدل تدفق NoShowScreen التفصيلي). */
    fun markNoShow(bookingId: String, playerId: String) = runAction {
        bookingRepository.markNoShow(bookingId, playerId)
    }

    private fun runAction(block: suspend () -> Unit) {
        // منع الضغط المزدوج (مثلاً "لم يحضر" مرتين بسرعة).
        if (_actionState.value is UiState.Loading) return
        viewModelScope.launch {
            _actionState.value = UiState.Loading
            try {
                block()
                _actionState.value = UiState.Success(Unit)
            } catch (e: Exception) {
                _actionState.value = UiState.Error(e.toOwnerErrorMessage())
            }
        }
    }
}

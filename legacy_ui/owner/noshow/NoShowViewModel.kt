package com.courtpulse.app.owner.noshow

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.courtpulse.app.data.model.Booking
import com.courtpulse.app.data.model.BookingStatus
import com.courtpulse.app.data.repository.OwnerBookingRepository
import com.courtpulse.app.data.repository.toOwnerErrorMessage
import com.courtpulse.app.owner.common.UiState
import com.courtpulse.app.data.session.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * شاشة: No-show Flow (owner/noshow/)
 * تسجيل عدم حضور اللاعب، عرض الاعتراض، ودعم حل النزاع من الجهة المخولة.
 * noShowCount يُحدَّث فقط من داخل OwnerBookingRepository.markNoShow (Transaction)،
 * لا يوجد أي مسار هنا يسمح للمالك بتعديله مباشرة.
 */
@HiltViewModel
class NoShowViewModel @Inject constructor(
    private val bookingRepository: OwnerBookingRepository,
    private val auth: SessionManager
) : ViewModel() {

    private val _bookingState = MutableStateFlow<UiState<Booking>>(UiState.Empty)
    val bookingState: StateFlow<UiState<Booking>> = _bookingState

    private val _actionState = MutableStateFlow<UiState<Unit>>(UiState.Empty)
    val actionState: StateFlow<UiState<Unit>> = _actionState

    /** يبحث عن الحجز بكوده ويتحقق أنه يخص ملعب المالك الحالي قبل عرضه. */
    fun loadBookingByCode(code: String) {
        val ownerId = auth.currentUserId
        if (ownerId == null) {
            _bookingState.value = UiState.Error("يجب تسجيل الدخول أولًا")
            return
        }
        if (code.isBlank()) {
            _bookingState.value = UiState.Error("اكتب كود الحجز")
            return
        }
        _actionState.value = UiState.Empty
        viewModelScope.launch {
            _bookingState.value = UiState.Loading
            try {
                val booking = bookingRepository.findByBookingCode(ownerId, code)
                _bookingState.value = if (booking == null) {
                    UiState.Error("لا يوجد حجز بهذا الكود يخص ملاعبك")
                } else {
                    UiState.Success(booking)
                }
            } catch (e: Exception) {
                _bookingState.value = UiState.Error(e.toOwnerErrorMessage())
            }
        }
    }

    fun markNoShow(bookingId: String, playerId: String) {
        runAction { bookingRepository.markNoShow(bookingId, playerId) }
    }


    /**
     * إصلاح: بعد نجاح أي عملية كانت الشاشة بتفضل عارضة الحالة القديمة (مثلاً confirmed بعد تسجيل الغياب)،
     * فالمالك يضغط تاني ويطلع خطأ. دلوقتي بنعيد قراءة الحجز بعد النجاح.
     */
    private fun runAction(block: suspend () -> Unit) {
        if (_actionState.value is UiState.Loading) return
        viewModelScope.launch {
            _actionState.value = UiState.Loading
            try {
                block()
                _actionState.value = UiState.Success(Unit)
                val currentId = (_bookingState.value as? UiState.Success)?.data?.id
                if (currentId != null) {
                    runCatching { bookingRepository.getBooking(currentId) }.getOrNull()?.let {
                        _bookingState.value = UiState.Success(it)
                    }
                }
            } catch (e: Exception) {
                _actionState.value = UiState.Error(e.toOwnerErrorMessage())
            }
        }
    }
}

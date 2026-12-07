package com.courtpulse.app.owner.noshow

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.courtpulse.app.data.model.Booking
import com.courtpulse.app.data.model.BookingStatus
import com.courtpulse.app.data.repository.OwnerBookingRepository
import com.courtpulse.app.data.repository.toOwnerErrorMessage
import com.courtpulse.app.owner.common.UiState
import com.google.firebase.auth.FirebaseAuth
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
    private val auth: FirebaseAuth
) : ViewModel() {

    private val _bookingState = MutableStateFlow<UiState<Booking>>(UiState.Empty)
    val bookingState: StateFlow<UiState<Booking>> = _bookingState

    private val _actionState = MutableStateFlow<UiState<Unit>>(UiState.Empty)
    val actionState: StateFlow<UiState<Unit>> = _actionState

    /** يبحث عن الحجز بكوده ويتحقق أنه يخص ملعب المالك الحالي قبل عرضه. */
    fun loadBookingByCode(code: String) {
        val ownerId = auth.currentUser?.uid
        if (ownerId == null) {
            _bookingState.value = UiState.Error("يجب تسجيل الدخول أولًا")
            return
        }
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

    /** يحل الاعتراض بإحدى الحالات النهائية المسموحة: completed / no_show / cancelled. */
    fun resolveDispute(bookingId: String, finalStatus: String, resolutionNote: String) {
        runAction { bookingRepository.resolveDispute(bookingId, finalStatus, resolutionNote) }
    }

    private fun runAction(block: suspend () -> Unit) {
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

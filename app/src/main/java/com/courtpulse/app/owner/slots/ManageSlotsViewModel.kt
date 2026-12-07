package com.courtpulse.app.owner.slots

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.courtpulse.app.data.model.Slot
import com.courtpulse.app.data.repository.SlotRepository
import com.courtpulse.app.data.repository.toOwnerErrorMessage
import com.courtpulse.app.owner.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * شاشة: Manage Slots (owner/slots/)
 * عرض/إنشاء/فتح/إغلاق Slots ليوم معيّن في ملعب معيّن.
 * Slot ID: {fieldId}_{date}_{startTime} — التكرار والتعارض مع slot محجوز
 * ممنوعان على مستوى SlotRepository.
 */
@HiltViewModel
class ManageSlotsViewModel @Inject constructor(
    private val slotRepository: SlotRepository
) : ViewModel() {

    private val _fieldId = MutableStateFlow<String?>(null)
    private val _date = MutableStateFlow<String?>(null)

    private val _slotsState = MutableStateFlow<UiState<List<Slot>>>(UiState.Empty)
    val slotsState: StateFlow<UiState<List<Slot>>> = _slotsState

    private val _actionState = MutableStateFlow<UiState<Unit>>(UiState.Empty)
    val actionState: StateFlow<UiState<Unit>> = _actionState

    /** يبدأ متابعة Slots ملعب في تاريخ معيّن. يُستدعى عند دخول الشاشة أو تغيير اليوم المختار. */
    fun observe(fieldId: String, date: String) {
        _fieldId.value = fieldId
        _date.value = date
        _slotsState.value = UiState.Loading
        slotRepository.observeSlots(fieldId, date)
            .onEach { slots ->
                _slotsState.value = if (slots.isEmpty()) UiState.Empty else UiState.Success(slots)
            }
            .catch { e -> _slotsState.value = UiState.Error(e.toOwnerErrorMessage()) }
            .launchIn(viewModelScope)
    }

    fun createSlot(startTime: String, endTime: String) {
        val fieldId = _fieldId.value ?: return
        val date = _date.value ?: return
        runAction { slotRepository.createSlot(fieldId, date, startTime, endTime) }
    }

    fun openSlot(slotId: String) = runAction { slotRepository.openSlot(slotId) }

    fun closeSlot(slotId: String) = runAction { slotRepository.closeSlot(slotId) }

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

@file:OptIn(ExperimentalCoroutinesApi::class)

package com.courtpulse.app.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.courtpulse.app.data.model.Booking
import com.courtpulse.app.data.model.Field
import com.courtpulse.app.data.repository.AdminRepository
import com.courtpulse.app.data.repository.toUserMessage
import com.courtpulse.app.data.session.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** لوحة الأدمن البسيطة: اعتماد/رفض الملاعب + حل النزاعات. */
@HiltViewModel
class AdminViewModel @Inject constructor(
    private val admin: AdminRepository,
    session: SessionManager
) : ViewModel() {

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages

    val fields: StateFlow<List<Field>> = session.session
        .flatMapLatest { if (it == null) flowOf(emptyList()) else admin.observeAllFields() }
        .catch { _messages.tryEmit(it.toUserMessage()); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val disputes: StateFlow<List<Booking>> = session.session
        .flatMapLatest { if (it == null) flowOf(emptyList()) else admin.observeDisputes() }
        .catch { _messages.tryEmit(it.toUserMessage()); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun approve(fieldId: String) = act("تم اعتماد الملعب") { admin.approveField(fieldId) }

    fun reject(fieldId: String) = act("تم رفض الملعب") { admin.rejectField(fieldId) }

    fun resolve(bookingId: String, inFavorOfPlayer: Boolean) = act("تم حل النزاع") {
        admin.resolveDispute(
            bookingId,
            inFavorOfPlayer,
            if (inFavorOfPlayer) "الأدمن: لصالح اللاعب" else "الأدمن: لصالح المالك"
        )
    }

    private fun act(success: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
                _messages.emit(success)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _messages.emit(e.toUserMessage())
            }
        }
    }
}

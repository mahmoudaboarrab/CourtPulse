package com.courtpulse.app.ui.app

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.courtpulse.app.data.fake.FakeAccounts
import com.courtpulse.app.data.fake.FakeBackend
import com.courtpulse.app.data.model.Booking
import com.courtpulse.app.data.model.Field
import com.courtpulse.app.data.model.Slot
import com.courtpulse.app.data.model.SlotStatus
import com.courtpulse.app.data.model.User
import com.courtpulse.app.data.model.UserRole
import com.courtpulse.app.data.repository.Backend
import com.courtpulse.app.data.repository.toUserMessage
import com.courtpulse.app.data.session.Session
import com.courtpulse.app.data.session.SessionManager
import com.courtpulse.app.services.FcmTokenSync
import com.courtpulse.app.services.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** الشاشات (Navigation بسيط بـ back stack جوه الـ ViewModel). */
sealed interface Screen {
    data object Home : Screen
    data class Court(val fieldId: String) : Screen
    data class OwnerCourt(val fieldId: String) : Screen
    data object RegisterCourt : Screen
}

/**
 * ViewModel واحد للتطبيق كله: بيكلم الـ Backend (Fake أو Remote حسب BuildConfig.USE_FAKE_BACKEND)
 * وبيعرض أي ApiException كرسالة للمستخدم.
 */
@HiltViewModel
class AppViewModel @Inject constructor(
    val backend: Backend,
    session: SessionManager,
    private val reminders: ReminderScheduler,
    private val tokenSync: FcmTokenSync
) : ViewModel() {

    val sessionFlow: StateFlow<Session?> = session.session
    val me: StateFlow<User?> = backend.observeMe().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val stack = mutableStateListOf<Screen>()
    val currentScreen: Screen get() = stack.lastOrNull() ?: Screen.Home

    var message by mutableStateOf<String?>(null)
        private set
    var messageIsError by mutableStateOf(false)
        private set
    var busy by mutableStateOf(false)
        private set

    fun open(screen: Screen) {
        message = null
        stack.add(screen)
    }

    fun back(): Boolean {
        if (stack.isEmpty()) return false
        stack.removeAt(stack.lastIndex)
        message = null
        return true
    }

    fun showMessage(text: String, isError: Boolean = true) {
        message = text
        messageIsError = isError
    }

    fun clearMessage() {
        message = null
    }

    private fun act(success: String? = null, block: suspend () -> Unit) {
        if (busy) return
        busy = true
        message = null
        viewModelScope.launch {
            try {
                block()
                if (success != null) showMessage(success, isError = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "action failed", e)
                showMessage(e.toUserMessage(), isError = true)
            } finally {
                busy = false
            }
        }
    }

    // ── Auth ──
    fun sendOtp(phone: String, onSent: () -> Unit) = act("اتبعت كود التحقق (التجريبي 123456)") {
        backend.sendOtp(phone)
        onSent()
    }

    fun verifyOtp(phone: String, otp: String, role: String) = act {
        backend.verifyOtp(phone, otp, role)
        afterLogin()
    }

    fun quickLogin(account: FakeAccounts.Account) = act {
        backend.sendOtp(account.phone)
        val role = if (account.role == UserRole.OWNER) UserRole.OWNER else UserRole.PLAYER
        backend.verifyOtp(account.phone, FakeAccounts.FAKE_OTP, role)
        afterLogin()
    }

    private fun afterLogin() {
        stack.clear()
        viewModelScope.launch { runCatching { tokenSync.syncCurrentToken() } }
    }

    fun logout() {
        backend.logout()
        stack.clear()
        message = null
    }

    fun resetFakeData() {
        val fake = backend as? FakeBackend ?: return
        fake.resetSeed()
        showMessage("البيانات التجريبية رجعت لحالتها الأولى", isError = false)
    }

    // ── Player ──
    fun book(fieldId: String, date: String, slotIds: List<String>, onBooked: (Booking) -> Unit) = act {
        val booking = backend.createBooking(fieldId, date, slotIds)
        runCatching { reminders.scheduleReminder(booking) }.onFailure { Log.w(TAG, "reminder", it) }
        onBooked(booking)
    }

    fun cancelBooking(booking: Booking) = act("اتلغى الحجز والموعد رجع متاح") {
        backend.cancelBooking(booking.id)
        runCatching { reminders.cancelReminder(booking.id) }
    }

    fun openDispute(bookingId: String, reason: String) = act("اتفتح نزاع وهيتراجع من الأدمن") {
        backend.openDispute(bookingId, reason)
    }

    // ── Owner ──
    fun registerCourt(field: Field) = act("الملعب اتسجل وفي انتظار موافقة الأدمن (pending)") {
        backend.createField(field)
        if (stack.lastOrNull() == Screen.RegisterCourt) stack.removeAt(stack.lastIndex)
    }

    fun addSlot(fieldId: String, date: String, start: String, end: String, onAdded: () -> Unit) =
        act("الموعد $start - $end اتضاف") {
            backend.createSlot(fieldId, date, start, end)
            onAdded()
        }

    fun toggleSlot(slot: Slot) = act {
        if (slot.status == SlotStatus.CLOSED) backend.openSlot(slot.id) else backend.closeSlot(slot.id)
    }

    fun markNoShow(booking: Booking) = act("اتسجل غياب ${booking.playerName} (عداد الغياب زاد 1)") {
        backend.markNoShow(booking.id, booking.playerId)
    }

    // ── Admin ──
    fun approveField(fieldId: String) = act("الملعب اتعتمد وبقى ظاهر للاعيبة") { backend.approveField(fieldId) }

    fun rejectField(fieldId: String) = act("الملعب اترفض") { backend.rejectField(fieldId) }

    fun resolveDispute(bookingId: String, inFavorOfPlayer: Boolean) =
        act(if (inFavorOfPlayer) "النزاع اتحل لصالح اللاعب" else "النزاع اتحل لصالح المالك") {
            backend.resolveDispute(bookingId, inFavorOfPlayer, "")
        }

    private companion object {
        const val TAG = "AppViewModel"
    }
}

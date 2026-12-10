@file:OptIn(ExperimentalCoroutinesApi::class)

package com.courtpulse.app.player

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.courtpulse.app.data.fake.FakeBackend
import com.courtpulse.app.data.model.Booking
import com.courtpulse.app.data.model.BookingStatus
import com.courtpulse.app.data.model.Field
import com.courtpulse.app.data.model.Slot
import com.courtpulse.app.data.model.SlotStatus
import com.courtpulse.app.data.model.UserRole
import com.courtpulse.app.data.repository.Backend
import com.courtpulse.app.data.repository.toUserMessage
import com.courtpulse.app.data.session.Session
import com.courtpulse.app.data.session.SessionManager
import com.courtpulse.app.player.model.MockPlayerData
import com.courtpulse.app.player.model.PlayerBookingStatus
import com.courtpulse.app.player.model.PlayerBookingUi
import com.courtpulse.app.player.model.PlayerFieldUi
import com.courtpulse.app.player.model.PlayerProfileUi
import com.courtpulse.app.player.model.PlayerSlotUi
import com.courtpulse.app.services.FcmTokenSync
import com.courtpulse.app.services.ReminderScheduler
import com.courtpulse.app.util.DateTimeUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * ViewModel واحد لكل شاشات اللاعب + تسجيل الدخول.
 * بيكلم Backend (Fake أو Remote) ويحوّل الـ Shared Models لـ UI Models الموجودة.
 */
@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val backend: Backend,
    private val session: SessionManager,
    private val fcmTokenSync: FcmTokenSync,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    val sessionState: StateFlow<Session?> = session.session

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy

    private val _lastBooking = MutableStateFlow<PlayerBookingUi?>(null)
    val lastBooking: StateFlow<PlayerBookingUi?> = _lastBooking

    private fun <T> whenLoggedIn(empty: T, source: () -> Flow<T>): Flow<T> =
        session.session.flatMapLatest { s -> if (s == null) flowOf(empty) else source() }
            .catch { report(it); emit(empty) }

    private val approvedFields: StateFlow<List<Field>> =
        whenLoggedIn(emptyList()) { backend.observeApprovedFields() }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val fields: StateFlow<List<PlayerFieldUi>> = approvedFields
        .map { list -> list.map { it.toUi() } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val bookings: StateFlow<List<PlayerBookingUi>> =
        combine(whenLoggedIn(emptyList()) { backend.observeMyBookings() }, approvedFields) { list, fs ->
            val byId = fs.associateBy { it.id }
            list.map { it.toUi(byId[it.fieldId]) }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val profile: StateFlow<PlayerProfileUi?> = backend.observeMe()
        .map { u -> u?.let { PlayerProfileUi(name = it.name, email = it.email, phone = it.phone, noShowCount = it.noShowCount) } }
        .catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // ───────── Auth ─────────

    suspend fun sendOtp(phone: String) = backend.sendOtp(phone)

    /** بيرجّع الدور النشط (player | owner | admin). */
    suspend fun verifyOtp(phone: String, otp: String, role: String): String {
        backend.verifyOtp(phone, otp, role)
        viewModelScope.launch { fcmTokenSync.syncCurrentToken() }
        return session.activeRole ?: UserRole.PLAYER
    }

    fun logout() {
        backend.logout()
        _lastBooking.value = null
    }

    val isFakeBackend: Boolean get() = backend is FakeBackend

    fun resetFakeData() {
        (backend as? FakeBackend)?.resetSeed()
        _messages.tryEmit("تمت إعادة تهيئة البيانات الوهمية")
    }

    // ───────── Slots / Booking ─────────

    fun slots(fieldId: String, date: String): Flow<List<PlayerSlotUi>> =
        backend.observeSlots(fieldId, date)
            .map { list -> list.map { it.toUi() } }
            .catch { report(it); emit(emptyList()) }

    fun book(fieldId: String, date: String, slotIds: List<String>, onSuccess: (bookingId: String) -> Unit) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val booking = backend.createBooking(fieldId, date, slotIds)
                _lastBooking.value = booking.toUi(approvedFields.value.firstOrNull { it.id == fieldId })
                runCatching { reminderScheduler.scheduleReminder(booking, DateTimeUtils.CAIRO) }
                    .onFailure { Log.w(TAG, "reminder schedule failed", it) }
                onSuccess(booking.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                report(e)
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun cancel(bookingId: String) = action("تم إلغاء الحجز") {
        backend.cancelBooking(bookingId)
        runCatching { reminderScheduler.cancelReminder(bookingId) }
    }

    fun dispute(bookingId: String, reason: String) = action("تم إرسال الاعتراض للأدمن") {
        backend.openDispute(bookingId, reason)
    }

    private fun action(successMessage: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
                _messages.emit(successMessage)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                report(e)
            }
        }
    }

    private fun report(e: Throwable) {
        Log.w(TAG, "error", e)
        _messages.tryEmit(e.toUserMessage())
    }

    // ───────── Mapping ─────────

    private fun Field.toUi() = PlayerFieldUi(
        id = id,
        name = name,
        area = area.ifBlank { address.substringBefore("•").trim() },
        address = address,
        format = format,
        surfaceType = surfaceType,
        rating = rating,
        reviewsCount = reviewsCount,
        pricePerHour = pricePerHour.roundToInt(),
        amenities = amenities,
        photosCount = images.size,
        isAvailableNow = true,
        description = description,
        imageUrls = images
    )

    private fun Slot.toUi() = PlayerSlotUi(
        id = id,
        startTime = startTime,
        endTime = endTime,
        isAvailable = status == SlotStatus.OPEN &&
            !runCatching { DateTimeUtils.isInPast(date, startTime) }.getOrDefault(true)
    )

    private fun Booking.toUi(field: Field?): PlayerBookingUi {
        val started = runCatching { DateTimeUtils.isInPast(date, startTime) }.getOrDefault(false)
        val uiStatus = when (status) {
            BookingStatus.COMPLETED -> PlayerBookingStatus.Completed
            BookingStatus.NO_SHOW -> PlayerBookingStatus.NoShow
            BookingStatus.DISPUTED -> PlayerBookingStatus.Disputed
            BookingStatus.CANCELLED -> PlayerBookingStatus.Cancelled
            else -> PlayerBookingStatus.Upcoming
        }
        val canDispute = disputeResolution == null && status != BookingStatus.DISPUTED && (
            status == BookingStatus.NO_SHOW || status == BookingStatus.COMPLETED ||
                (status == BookingStatus.CONFIRMED && started)
            )
        return PlayerBookingUi(
            id = id,
            fieldId = fieldId,
            fieldName = fieldName,
            area = field?.area?.ifBlank { null } ?: field?.address?.substringBefore("•")?.trim().orEmpty(),
            dateLabel = MockPlayerData.dateLabel(date),
            timeRange = "$startTime – $endTime",
            bookingCode = bookingCode,
            amount = amount.roundToInt(),
            status = uiStatus,
            playerArrived = playerArrived,
            canCancel = status == BookingStatus.CONFIRMED && !started,
            canDispute = canDispute,
            isPast = started,
            disputeResolution = disputeResolution
        )
    }

    private companion object {
        const val TAG = "PlayerViewModel"
    }
}

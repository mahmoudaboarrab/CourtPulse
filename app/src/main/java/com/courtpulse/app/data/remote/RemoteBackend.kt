@file:OptIn(ExperimentalCoroutinesApi::class)

package com.courtpulse.app.data.remote

import android.util.Log
import com.courtpulse.app.data.model.Booking
import com.courtpulse.app.data.model.Field
import com.courtpulse.app.data.model.Slot
import com.courtpulse.app.data.model.User
import com.courtpulse.app.data.model.UserRole
import com.courtpulse.app.data.model.isAdminRole
import com.courtpulse.app.data.repository.ApiException
import com.courtpulse.app.data.repository.Backend
import com.courtpulse.app.data.session.Session
import com.courtpulse.app.data.session.SessionManager
import com.google.gson.Gson
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import retrofit2.HttpException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * تنفيذ Retrofit (Skeleton) — بيشتغل لما USE_FAKE_BACKEND = false.
 * القوائم بتتجاب من السيرفر وبتتعمل refresh بعد أي عملية كتابة (مفيش Realtime في REST).
 * العمليات اللي مالهاش endpoint في العقد الحالي بترمي ApiException(code = not_implemented).
 */
@Singleton
class RemoteBackend @Inject constructor(
    private val api: ApiService,
    private val gson: Gson,
    private val session: SessionManager
) : Backend {

    private val refresh = MutableStateFlow(0)
    private fun bump() { refresh.value = refresh.value + 1 }

    /** يحوّل أخطاء HTTP لـ ApiException(message, code) من جسم {message, code}. */
    private suspend fun <T> call(block: suspend () -> T): T = try {
        block()
    } catch (e: HttpException) {
        val raw = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
        val parsed = runCatching { gson.fromJson(raw, ApiError::class.java) }.getOrNull()
        throw ApiException(
            message = parsed?.message ?: "خطأ من السيرفر (${e.code()})",
            code = parsed?.code ?: "http_${e.code()}",
            httpStatus = e.code()
        )
    }

    private fun <T> live(fallback: T, fetch: suspend () -> T): Flow<T> =
        refresh.flatMapLatest { flow { emit(call { fetch() }) } }
            .catch { Log.w(TAG, "fetch failed", it); emit(fallback) }

    private fun notImplemented(endpoint: String): Nothing =
        throw ApiException("العملية دي مالهاش endpoint لسه ($endpoint)", "not_implemented", 501)

    // ── Auth ──
    override suspend fun sendOtp(phone: String) = call { api.sendOtp(SendOtpRequest(phone)) }

    override suspend fun verifyOtp(phone: String, otp: String, role: String): User {
        val res = call { api.verifyOtp(VerifyOtpRequest(phone, otp, role)) }
        val activeRole = if (res.user.isAdminRole()) UserRole.ADMIN else role
        session.save(Session(user = res.user, token = res.token, activeRole = activeRole))
        bump()
        return res.user
    }

    override fun observeMe(): Flow<User?> = session.session.map { it?.user }

    override suspend fun registerFcmToken(token: String) = call { api.registerFcmToken(FcmTokenRequest(token)) }

    override fun logout() = session.clear()

    // ── Courts ──
    override fun observeApprovedFields(): Flow<List<Field>> = live(emptyList()) { api.getCourts() }

    override suspend fun getField(fieldId: String): Field? =
        call { api.getCourts() }.firstOrNull { it.id == fieldId }
            ?: runCatching { call { api.ownerCourts() } }.getOrNull()?.firstOrNull { it.id == fieldId }

    // ── Slots ──
    override fun observeSlots(fieldId: String, date: String): Flow<List<Slot>> =
        live(emptyList()) { api.getSlots(fieldId, date) }

    override suspend fun createSlot(fieldId: String, date: String, startTime: String, endTime: String) {
        call { api.createSlot(CreateSlotRequest(fieldId, date, startTime, endTime)) }
        bump()
    }

    override suspend fun openSlot(slotId: String): Unit = notImplemented("POST /owner/slots/{id}/open")
    override suspend fun closeSlot(slotId: String): Unit = notImplemented("POST /owner/slots/{id}/close")

    // ── Bookings (player) ──
    override suspend fun createBooking(fieldId: String, date: String, slotIds: List<String>): Booking =
        call { api.createBooking(CreateBookingRequest(fieldId, date, slotIds)) }.also { bump() }

    override fun observeMyBookings(): Flow<List<Booking>> = live(emptyList()) { api.myBookings() }

    override suspend fun getBooking(bookingId: String): Booking? =
        runCatching { call { api.myBookings() } }.getOrNull()?.firstOrNull { it.id == bookingId }
            ?: runCatching { call { api.ownerBookings() } }.getOrNull()?.firstOrNull { it.id == bookingId }

    override suspend fun cancelBooking(bookingId: String) {
        call { api.cancelBooking(bookingId) }
        bump()
    }

    override suspend fun openDispute(bookingId: String, reason: String) {
        call { api.openDispute(bookingId, DisputeRequest(reason)) }
        bump()
    }

    // ── Owner fields ──
    override fun observeOwnerFields(ownerId: String): Flow<List<Field>> = live(emptyList()) { api.ownerCourts() }

    override fun newFieldId(): String = ""

    override suspend fun createField(field: Field, fieldId: String?): String =
        call { api.createCourt(field) }.id.also { bump() }

    override suspend fun updateField(fieldId: String, updates: Map<String, Any?>): Unit =
        notImplemented("PATCH /owner/courts/{id}")

    // ── Owner bookings ──
    override fun observeOwnerBookings(ownerId: String): Flow<List<Booking>> = live(emptyList()) { api.ownerBookings() }

    override suspend fun findByBookingCode(ownerId: String, code: String): Booking? {
        val normalized = code.trim().uppercase()
        return call { api.ownerBookings() }.firstOrNull { it.bookingCode == normalized }
    }

    override suspend fun confirmPayment(bookingId: String): Unit = notImplemented("POST /owner/bookings/{id}/confirm-payment")
    override suspend fun markCompleted(bookingId: String): Unit = notImplemented("POST /owner/bookings/{id}/complete")
    override suspend fun markPlayerArrived(bookingId: String): Unit = notImplemented("POST /owner/bookings/{id}/arrived")

    override suspend fun markNoShow(bookingId: String, playerId: String) {
        call { api.markNoShow(bookingId) }
        bump()
    }

    // ── Admin ──
    override fun observeAllFields(): Flow<List<Field>> = live(emptyList()) { api.adminCourts() }

    override suspend fun approveField(fieldId: String) {
        call { api.approveCourt(fieldId, ApproveCourtRequest(approved = true)) }
        bump()
    }

    override suspend fun rejectField(fieldId: String) {
        call { api.approveCourt(fieldId, ApproveCourtRequest(approved = false)) }
        bump()
    }

    override fun observeDisputes(): Flow<List<Booking>> = live(emptyList()) { api.adminDisputes() }

    override suspend fun resolveDispute(bookingId: String, inFavorOfPlayer: Boolean, note: String) {
        call { api.resolveDispute(bookingId, ResolveDisputeRequest(if (inFavorOfPlayer) "player" else "owner", note)) }
        bump()
    }

    private companion object {
        const val TAG = "RemoteBackend"
    }
}

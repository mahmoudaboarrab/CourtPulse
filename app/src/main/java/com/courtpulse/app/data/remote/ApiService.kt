package com.courtpulse.app.data.remote

import com.courtpulse.app.data.model.Booking
import com.courtpulse.app.data.model.Field
import com.courtpulse.app.data.model.Slot
import com.courtpulse.app.data.model.User
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * عقد الـ REST API اللي المفروض Laravel ينفذه (Skeleton — مفيش سيرفر هنا).
 * - الـ JSON بنفس أسماء الحقول (camelCase) في data/model.
 * - date = yyyy-MM-dd ، time = HH:mm (أو 24:00) ، createdAt/updatedAt = ISO 8601 بتوقيت Africa/Cairo
 *   (أو epoch millis — الـ Gson adapter بيقبل الاتنين).
 * - أي خطأ: HTTP 4xx/5xx وجسم {"message": "...", "code": "..."}.
 * - التوكن: Authorization: Bearer <token> (بيتضاف تلقائي من الـ Interceptor في BackendModule).
 */
interface ApiService {

    // ── Auth ──
    @POST("auth/send-otp")
    suspend fun sendOtp(@Body body: SendOtpRequest)

    @POST("auth/verify-otp")
    suspend fun verifyOtp(@Body body: VerifyOtpRequest): AuthResponse

    @POST("auth/fcm-token")
    suspend fun registerFcmToken(@Body body: FcmTokenRequest)

    // ── Player ──
    @GET("courts")
    suspend fun getCourts(): List<Field>

    @GET("courts/{id}/slots")
    suspend fun getSlots(@Path("id") fieldId: String, @Query("date") date: String): List<Slot>

    @POST("bookings")
    suspend fun createBooking(@Body body: CreateBookingRequest): Booking

    @GET("bookings/mine")
    suspend fun myBookings(): List<Booking>

    @POST("bookings/{id}/cancel")
    suspend fun cancelBooking(@Path("id") bookingId: String): Booking

    @POST("bookings/{id}/dispute")
    suspend fun openDispute(@Path("id") bookingId: String, @Body body: DisputeRequest): Booking

    // ── Owner ──
    @POST("owner/courts")
    suspend fun createCourt(@Body field: Field): Field

    @GET("owner/bookings")
    suspend fun ownerBookings(): List<Booking>

    @POST("owner/slots")
    suspend fun createSlot(@Body body: CreateSlotRequest): Slot

    @POST("owner/bookings/{id}/no-show")
    suspend fun markNoShow(@Path("id") bookingId: String): Booking

    // ── Admin ──
    @POST("admin/courts/{id}/approve")
    suspend fun approveCourt(@Path("id") fieldId: String, @Body body: ApproveCourtRequest): Field

    @POST("admin/disputes/{id}/resolve")
    suspend fun resolveDispute(@Path("id") bookingId: String, @Body body: ResolveDisputeRequest): Booking

    // ── إضافية (مقترحة) — الشاشات محتاجاها للقوائم، ومش في القائمة الأساسية ──
    @GET("owner/courts")
    suspend fun ownerCourts(): List<Field>

    @GET("admin/courts")
    suspend fun adminCourts(): List<Field>

    @GET("admin/disputes")
    suspend fun adminDisputes(): List<Booking>
}

data class SendOtpRequest(val phone: String)
data class VerifyOtpRequest(val phone: String, val otp: String, val role: String)
data class AuthResponse(val token: String, val user: User)
data class FcmTokenRequest(val token: String, val platform: String = "android")
data class CreateBookingRequest(val fieldId: String, val date: String, val slotIds: List<String>)
data class DisputeRequest(val reason: String)
data class CreateSlotRequest(val fieldId: String, val date: String, val startTime: String, val endTime: String)
/** approved = false → rejected. */
data class ApproveCourtRequest(val approved: Boolean, val note: String? = null)
/** inFavorOf = "player" | "owner". */
data class ResolveDisputeRequest(val inFavorOf: String, val note: String)
/** شكل الخطأ الموحد. */
data class ApiError(val message: String? = null, val code: String? = null)

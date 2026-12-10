package com.courtpulse.app.data.repository

import com.courtpulse.app.data.model.Booking
import com.courtpulse.app.data.model.Field
import com.courtpulse.app.data.model.NoShowReport
import com.courtpulse.app.data.model.Slot
import com.courtpulse.app.data.model.User
import kotlinx.coroutines.flow.Flow

/*
 * طبقة الـ Repository: كل الشاشات بتكلم الواجهة دي بس.
 * تنفيذين: FakeBackend (data/fake — الافتراضي، BuildConfig.USE_FAKE_BACKEND = true) و RemoteBackend (data/remote — Retrofit/Laravel).
 * الأخطاء المنطقية بتترمي ApiException(message, code) بنفس شكل أخطاء الـ API: {message, code}.
 */

interface AuthRepository {
    /** POST auth/email/send-otp */
    suspend fun sendEmailOtp(email: String)
    /** POST auth/email/verify-otp — بيحفظ الجلسة. */
    suspend fun verifyEmailOtp(email: String, otp: String): User
    /** POST auth/google — في الـ Fake [idTokenOrEmail] = إيميل الحساب المختار. */
    suspend fun signInWithGoogle(idTokenOrEmail: String): User
    fun observeMe(): Flow<User?>
    /** POST me/account-type */
    suspend fun chooseAccountType(type: String)
    /** POST me/accept-terms */
    suspend fun acceptTerms()
    /** PUT me */
    suspend fun updateProfile(name: String, phone: String)
    /** POST auth/fcm-token */
    suspend fun registerFcmToken(token: String)
    fun logout()
}

interface PlayerRepository {
    /** GET courts (approved بس، ومعاها availableNow). */
    fun observeApprovedFields(): Flow<List<Field>>
    /** GET courts/{id} */
    suspend fun getField(fieldId: String): Field?
    /** GET courts/{id}/slots?date= */
    fun observeSlots(fieldId: String, date: String): Flow<List<Slot>>
    /** POST/DELETE favorites/{fieldId} — بيرجّع الحالة الجديدة. */
    suspend fun toggleFavorite(fieldId: String): Boolean
    /** POST bookings — ساعة أو أكتر متتالية. */
    suspend fun createBooking(fieldId: String, date: String, slotIds: List<String>): Booking
    /** GET bookings/mine */
    fun observeMyBookings(): Flow<List<Booking>>
    suspend fun getBooking(bookingId: String): Booking?
    /** POST bookings/{id}/cancel — مجاني لحد 4 ساعات قبل الموعد. */
    suspend fun cancelBooking(bookingId: String)
    /** POST bookings/{id}/arrived — زر "أنا موجود" (إشعار للمالك). */
    suspend fun imHere(bookingId: String)
    /** POST bookings/{id}/rate */
    suspend fun rateBooking(bookingId: String, stars: Int, comment: String?)
    /** GET me/no-show-reports */
    fun observeMyNoShowReports(): Flow<List<NoShowReport>>
    /** POST no-show-reports/{id}/objection — زر "أنا كنت موجود". */
    suspend fun objectNoShow(reportId: String, text: String)
    /** POST field-requests — "سجل ملعبك" (بيتعمل pending). */
    suspend fun submitFieldRequest(field: Field): String
    /** GET field-requests/mine + ملاعبي — كل الملاعب اللي الحساب ده صاحبها بكل حالاتها. */
    fun observeMyFields(): Flow<List<Field>>
}

interface OwnerRepository {
    /** GET owner/fields/{id}/bookings */
    fun observeFieldBookings(fieldId: String): Flow<List<Booking>>
    /** GET owner/fields/{id}/no-show-reports */
    fun observeFieldNoShowReports(fieldId: String): Flow<List<NoShowReport>>
    /** POST owner/bookings/{id}/confirm — تأكيد استلام الدفع + تأكيد الحجز → attended. */
    suspend fun confirmPaymentAndBooking(bookingId: String)
    /** POST owner/bookings/{id}/no-show — بعد 30 دقيقة من البداية. */
    suspend fun reportNoShow(bookingId: String, reason: String)
    /** POST owner/no-show-reports/{id}/respond */
    suspend fun respondToObjection(reportId: String, accept: Boolean, reply: String)
    /** POST owner/slots/{id}/open | close — الفاضي والمستقبلي بس. */
    suspend fun setSlotOpen(slotId: String, open: Boolean)
    /** POST owner/fields/{id}/days/{date}/open | close */
    suspend fun setDayOpen(fieldId: String, date: String, open: Boolean)
    /** PUT owner/fields/{id} — الصور، الإمكانيات، ساعات العمل، سياسة الإلغاء. */
    suspend fun updateField(
        fieldId: String,
        images: List<String>,
        amenities: List<String>,
        workingHoursStart: String,
        workingHoursEnd: String,
        cancellationPolicy: String
    )
}

interface AdminRepository {
    /** GET admin/field-requests */
    fun observeFieldRequests(): Flow<List<Field>>
    /** POST admin/field-requests/{id}/approve — الحساب بياخد دور owner. */
    suspend fun approveFieldRequest(fieldId: String)
    /** POST admin/field-requests/{id}/reject — السبب بيتبعت للاعب. */
    suspend fun rejectFieldRequest(fieldId: String, reason: String)
}

interface Backend : AuthRepository, PlayerRepository, OwnerRepository, AdminRepository

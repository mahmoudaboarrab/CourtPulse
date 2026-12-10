package com.courtpulse.app.data.repository

import com.courtpulse.app.data.model.Booking
import com.courtpulse.app.data.model.Field
import com.courtpulse.app.data.model.Slot
import com.courtpulse.app.data.model.User
import kotlinx.coroutines.flow.Flow

/*
 * طبقة الـ Repository: الشاشات والـ ViewModels بتكلم الواجهات دي بس.
 * ليها تنفيذين:
 *  - FakeBackend   (data/fake)   ← بيانات وهمية جوه التطبيق — الافتراضي (BuildConfig.USE_FAKE_BACKEND = true)
 *  - RemoteBackend (data/remote) ← Retrofit على REST API (Laravel)
 * الاختيار بيحصل في di/BackendModule.kt.
 *
 * أي خطأ منطقي (موعد محجوز، OTP غلط...) بيترمي كـ ApiException(message, code) — نفس شكل أخطاء الـ API.
 */

/** تسجيل الدخول بالـ OTP. الجلسة نفسها (user + token + الدور) في SessionManager. */
interface AuthRepository {
    suspend fun sendOtp(phone: String)

    /** [role] = player | owner (الأدمن بيتحدد من السيرفر). بيحفظ الجلسة في SessionManager ويرجّع المستخدم. */
    suspend fun verifyOtp(phone: String, otp: String, role: String): User

    /** المستخدم الحالي محدّث (مثلاً noShowCount بعد ما المالك يسجّل غياب). */
    fun observeMe(): Flow<User?>

    suspend fun registerFcmToken(token: String)

    fun logout()
}

/** الملاعب من ناحية اللاعب: المعتمدة (approved) بس. */
interface CourtRepository {
    fun observeApprovedFields(): Flow<List<Field>>
    suspend fun getField(fieldId: String): Field?
}

/** المواعيد: قراءة (لاعب/مالك) + إنشاء وفتح وقفل (مالك). */
interface SlotRepository {
    fun observeSlots(fieldId: String, date: String): Flow<List<Slot>>
    suspend fun createSlot(fieldId: String, date: String, startTime: String, endTime: String)
    suspend fun openSlot(slotId: String)
    suspend fun closeSlot(slotId: String)
}

/** حجوزات اللاعب الحالي. */
interface BookingRepository {
    /** ساعة أو أكتر متتالية في نفس اليوم. بيرجّع الحجز بالكود العشوائي والسعر المحسوب. */
    suspend fun createBooking(fieldId: String, date: String, slotIds: List<String>): Booking
    fun observeMyBookings(): Flow<List<Booking>>
    suspend fun getBooking(bookingId: String): Booking?
    suspend fun cancelBooking(bookingId: String)
    suspend fun openDispute(bookingId: String, reason: String)
}

/** ملاعب المالك. المالك مايقدرش يغيّر status (الملعب الجديد دايمًا pending). */
interface OwnerFieldRepository {
    fun observeOwnerFields(ownerId: String): Flow<List<Field>>
    suspend fun getField(fieldId: String): Field?
    fun newFieldId(): String
    suspend fun createField(field: Field, fieldId: String? = null): String
    suspend fun updateField(fieldId: String, updates: Map<String, Any?>)
}

/** حجوزات ملاعب المالك الحالي بس. */
interface OwnerBookingRepository {
    fun observeOwnerBookings(ownerId: String): Flow<List<Booking>>
    suspend fun findByBookingCode(ownerId: String, code: String): Booking?
    suspend fun getBooking(bookingId: String): Booking?
    suspend fun confirmPayment(bookingId: String)
    suspend fun markCompleted(bookingId: String)
    suspend fun markPlayerArrived(bookingId: String)
    /** status → no_show و noShowCount للاعب +1. */
    suspend fun markNoShow(bookingId: String, playerId: String = "")
}

/** الأدمن: اعتماد/رفض الملاعب وحل النزاعات. */
interface AdminRepository {
    fun observeAllFields(): Flow<List<Field>>
    suspend fun approveField(fieldId: String)
    suspend fun rejectField(fieldId: String)
    /** الحجوزات اللي عليها نزاع (مفتوح أو اتحل). */
    fun observeDisputes(): Flow<List<Booking>>
    /** [inFavorOfPlayer] = true → completed (ولو كان غياب بيتشال من noShowCount)، false → بترجع لحالتها قبل النزاع. */
    suspend fun resolveDispute(bookingId: String, inFavorOfPlayer: Boolean, note: String)
}

/** تنفيذ واحد بيغطي كل الواجهات (Fake أو Remote). */
interface Backend :
    AuthRepository,
    CourtRepository,
    SlotRepository,
    BookingRepository,
    OwnerFieldRepository,
    OwnerBookingRepository,
    AdminRepository {
    // نفس التوقيع موجود في أكتر من واجهة — تنفيذ واحد يكفي.
    override suspend fun getField(fieldId: String): Field?
    override suspend fun getBooking(bookingId: String): Booking?
}

package com.courtpulse.app.data.fake

import android.content.Context
import android.util.Log
import com.courtpulse.app.data.model.Booking
import com.courtpulse.app.data.model.BookingStatus
import com.courtpulse.app.data.model.Field
import com.courtpulse.app.data.model.FieldStatus
import com.courtpulse.app.data.model.GeoPoint
import com.courtpulse.app.data.model.Slot
import com.courtpulse.app.data.model.SlotStatus
import com.courtpulse.app.data.model.User
import com.courtpulse.app.data.model.UserRole
import com.courtpulse.app.data.model.isAdminRole
import com.courtpulse.app.data.repository.ApiException
import com.courtpulse.app.data.repository.Backend
import com.courtpulse.app.data.session.Session
import com.courtpulse.app.data.session.SessionManager
import com.courtpulse.app.services.CodeGenerator
import com.courtpulse.app.util.DateTimeUtils
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * باك اند وهمي كامل جوه التطبيق (الافتراضي — BuildConfig.USE_FAKE_BACKEND = true).
 * - البيانات في الذاكرة (StateFlow) وبتتحفظ في filesDir/fake_backend.json، فبتفضل بعد قفل التطبيق
 *   وبعد التبديل بين الحسابات.
 * - لو اليوم اتغير، الـ Seed بيتولد من جديد عشان المواعيد تفضل "من النهارده لـ 7 أيام".
 * - نفس القواعد اللي المفروض Laravel يطبقها: حجز open بس، منع الساعات اللي عدّت، منع تداخل المواعيد،
 *   السعر = pricePerHour × الساعات، كود حجز عشوائي فريد، المالك مايعتمدش ملعبه، الأدمن بيحل النزاع.
 */
@Singleton
class FakeBackend @Inject constructor(
    @ApplicationContext context: Context,
    private val gson: Gson,
    private val session: SessionManager
) : Backend {

    private val file = File(context.filesDir, "fake_backend.json")
    private val lock = Any()
    private val db = MutableStateFlow(loadOrSeed())

    // ───────────────────────── Infrastructure ─────────────────────────

    private fun todayString() = DateTimeUtils.formatDate(DateTimeUtils.todayCairo())

    private fun loadOrSeed(): FakeDb {
        val loaded = runCatching {
            if (file.exists()) gson.fromJson(file.readText(), FakeDb::class.java) else null
        }.onFailure { Log.w(TAG, "fake_backend.json تالف — هيتعمل Seed جديد", it) }.getOrNull()
        if (loaded != null && loaded.seedDate == todayString()) return loaded
        return FakeSeed.build(DateTimeUtils.todayCairo()).also { persist(it) }
    }

    /** زرار Debug: يرجّع البيانات الوهمية لحالتها الأولى. */
    fun resetSeed() = synchronized(lock) {
        val fresh = FakeSeed.build(DateTimeUtils.todayCairo())
        db.value = fresh
        persist(fresh)
        Log.i(TAG, "تمت إعادة تهيئة البيانات الوهمية")
    }

    private fun persist(data: FakeDb) {
        runCatching { file.writeText(gson.toJson(data)) }.onFailure { Log.w(TAG, "فشل حفظ البيانات الوهمية", it) }
    }

    private fun <T> mutate(block: (FakeDb) -> Pair<FakeDb, T>): T = synchronized(lock) {
        val (newDb, result) = block(db.value)
        db.value = newDb
        persist(newDb)
        result
    }

    private fun fail(message: String, code: String = "validation_error"): Nothing =
        throw ApiException(message, code, 422)

    private fun now() = System.currentTimeMillis()
    private fun shortId() = UUID.randomUUID().toString().replace("-", "").take(10)

    private fun me(): User {
        val uid = session.currentUserId ?: fail("لازم تسجّل دخول الأول", "unauthenticated")
        return db.value.users.firstOrNull { it.uid == uid } ?: fail("الجلسة منتهية، سجّل دخول تاني", "unauthenticated")
    }

    private fun requireAdmin() {
        if (!me().isAdminRole()) fail("العملية دي للأدمن بس", "forbidden")
    }

    private fun FakeDb.booking(id: String) = bookings.firstOrNull { it.id == id } ?: fail("الحجز غير موجود", "not_found")
    private fun FakeDb.withBooking(b: Booking) = copy(bookings = bookings.map { if (it.id == b.id) b else it })
    private fun FakeDb.withUser(uid: String, f: (User) -> User) = copy(users = users.map { if (it.uid == uid) f(it) else it })

    private fun requireOwnerOf(b: Booking) {
        if (b.ownerId != me().uid) fail("الحجز ده مش على ملاعبك", "forbidden")
    }

    private fun started(b: Booking) =
        runCatching { DateTimeUtils.isInPast(b.date, b.startTime) }.getOrDefault(true)

    private fun normalizePhone(phone: String) = phone.filter { it.isDigit() }

    // ───────────────────────── Auth ─────────────────────────

    override suspend fun sendOtp(phone: String) {
        val p = normalizePhone(phone)
        if (p.length < 8) fail("رقم الموبايل غير صحيح", "invalid_phone")
        Log.i(TAG, "[fake] POST /auth/send-otp phone=$p → الكود ${FakeAccounts.FAKE_OTP}")
    }

    override suspend fun verifyOtp(phone: String, otp: String, role: String): User {
        val p = normalizePhone(phone)
        if (p.length < 8) fail("رقم الموبايل غير صحيح", "invalid_phone")
        if (otp.trim() != FakeAccounts.FAKE_OTP) fail("كود التحقق غلط (الكود التجريبي 123456)", "invalid_otp")
        val requested = if (role == UserRole.OWNER) UserRole.OWNER else UserRole.PLAYER
        val user = mutate { d ->
            val existing = d.users.firstOrNull { it.phone == p }
            when {
                existing == null -> {
                    val created = User(
                        uid = "u_${shortId()}", name = "مستخدم ${p.takeLast(4)}", phone = p,
                        roles = listOf(requested), createdAt = now()
                    )
                    d.copy(users = d.users + created) to created
                }
                existing.isAdminRole() || requested in existing.roles -> d to existing
                else -> {
                    val updated = existing.copy(roles = existing.roles + requested)
                    d.withUser(existing.uid) { updated } to updated
                }
            }
        }
        val activeRole = if (user.isAdminRole()) UserRole.ADMIN else requested
        session.save(Session(user = user, token = "fake-token-${user.uid}", activeRole = activeRole))
        Log.i(TAG, "[fake] POST /auth/verify-otp → ${user.uid} ($activeRole)")
        return user
    }

    override fun observeMe(): Flow<User?> =
        combine(db, session.session) { d, s -> s?.let { current -> d.users.firstOrNull { it.uid == current.user.uid } } }
            .distinctUntilChanged()

    override suspend fun registerFcmToken(token: String) {
        val uid = session.currentUserId ?: return
        mutate { d -> d.withUser(uid) { it.copy(fcmToken = token) } to Unit }
        Log.i(TAG, "[fake] POST /auth/fcm-token user=$uid token=$token")
    }

    override fun logout() {
        session.clear()
    }

    // ───────────────────────── Courts (player) ─────────────────────────

    override fun observeApprovedFields(): Flow<List<Field>> =
        db.map { d -> d.fields.filter { it.status == FieldStatus.APPROVED } }.distinctUntilChanged()

    override suspend fun getField(fieldId: String): Field? = db.value.fields.firstOrNull { it.id == fieldId }

    // ───────────────────────── Slots ─────────────────────────

    override fun observeSlots(fieldId: String, date: String): Flow<List<Slot>> =
        db.map { d ->
            d.slots.filter { it.fieldId == fieldId && it.date == date }
                .sortedBy { runCatching { DateTimeUtils.minutesOfDay(it.startTime) }.getOrDefault(Int.MAX_VALUE) }
        }.distinctUntilChanged()

    override suspend fun createSlot(fieldId: String, date: String, startTime: String, endTime: String) {
        val cleanDate = date.trim()
        val cleanStart = startTime.trim()
        val cleanEnd = endTime.trim()
        if (!DateTimeUtils.isValidDate(cleanDate)) fail("التاريخ لازم يكون بصيغة yyyy-MM-dd")
        if (!DateTimeUtils.isValidTime(cleanStart, allowEndOfDay = false)) fail("وقت البداية لازم يكون بصيغة HH:mm")
        if (!DateTimeUtils.isValidTime(cleanEnd)) fail("وقت النهاية لازم يكون بصيغة HH:mm أو 24:00")
        val newStart = DateTimeUtils.minutesOfDay(cleanStart)
        val newEnd = DateTimeUtils.minutesOfDay(cleanEnd)
        if (newEnd <= newStart) fail("وقت النهاية لازم يكون بعد وقت البداية")
        if (DateTimeUtils.isInPast(cleanDate, cleanStart)) fail("مينفعش تعمل موعد في وقت فات", "slot_in_past")
        val uid = me().uid

        mutate { d ->
            val field = d.fields.firstOrNull { it.id == fieldId } ?: fail("الملعب غير موجود", "not_found")
            if (field.ownerId != uid) fail("الملعب ده مش بتاعك", "forbidden")
            val ws = field.workingHoursStart
            val we = field.workingHoursEnd
            if (DateTimeUtils.isValidTime(ws, allowEndOfDay = false) && DateTimeUtils.isValidTime(we)) {
                if (newStart < DateTimeUtils.minutesOfDay(ws) || newEnd > DateTimeUtils.minutesOfDay(we)) {
                    fail("الموعد لازم يكون جوه ساعات العمل ($ws - $we)")
                }
            }
            // منع التداخل (مثلاً 18:00-19:00 مع 18:30-19:30) لنفس الملعب في نفس اليوم.
            val overlapping = d.slots.firstOrNull { s ->
                s.fieldId == fieldId && s.date == cleanDate && runCatching {
                    newStart < DateTimeUtils.minutesOfDay(s.endTime) && DateTimeUtils.minutesOfDay(s.startTime) < newEnd
                }.getOrDefault(false)
            }
            if (overlapping != null) {
                fail("الموعد متداخل مع موعد موجود: ${overlapping.startTime} - ${overlapping.endTime}", "slot_overlap")
            }
            val slot = Slot(
                id = DateTimeUtils.buildSlotId(fieldId, cleanDate, cleanStart), fieldId = fieldId, date = cleanDate,
                startTime = cleanStart, endTime = cleanEnd, status = SlotStatus.OPEN, createdAt = now(), updatedAt = now()
            )
            d.copy(slots = d.slots + slot) to Unit
        }
    }

    private fun setSlotStatus(slotId: String, status: String) {
        val uid = me().uid
        mutate { d ->
            val slot = d.slots.firstOrNull { it.id == slotId } ?: fail("الموعد غير موجود", "not_found")
            val field = d.fields.firstOrNull { it.id == slot.fieldId }
            if (field?.ownerId != uid) fail("الموعد ده مش على ملاعبك", "forbidden")
            if (slot.status == SlotStatus.BOOKED) fail("لا يمكن تغيير حالة موعد محجوز حاليًا", "slot_booked")
            if (status == SlotStatus.OPEN && DateTimeUtils.isInPast(slot.date, slot.startTime)) {
                fail("مينفعش تفتح موعد وقته فات", "slot_in_past")
            }
            d.copy(slots = d.slots.map { if (it.id == slotId) it.copy(status = status, updatedAt = now()) else it }) to Unit
        }
    }

    override suspend fun openSlot(slotId: String) = setSlotStatus(slotId, SlotStatus.OPEN)

    override suspend fun closeSlot(slotId: String) = setSlotStatus(slotId, SlotStatus.CLOSED)

    // ───────────────────────── Bookings (player) ─────────────────────────

    override suspend fun createBooking(fieldId: String, date: String, slotIds: List<String>): Booking {
        val user = me()
        if (slotIds.isEmpty()) fail("اختار موعد واحد على الأقل")
        return mutate { d ->
            val field = d.fields.firstOrNull { it.id == fieldId && it.status == FieldStatus.APPROVED }
                ?: fail("الملعب مش متاح للحجز", "not_found")
            val slots = slotIds.distinct()
                .map { id -> d.slots.firstOrNull { it.id == id } ?: fail("الموعد غير موجود", "not_found") }
                .sortedBy { DateTimeUtils.minutesOfDay(it.startTime) }
            slots.forEach { s ->
                if (s.fieldId != fieldId || s.date != date) fail("الموعد مش تبع الملعب أو اليوم ده")
                if (s.status == SlotStatus.BOOKED) fail("الموعد ${s.startTime} اتحجز قبل كده", "slot_already_booked")
                if (DateTimeUtils.isInPast(s.date, s.startTime)) {
                    fail("الموعد ${s.startTime} وقته عدّى، مينفعش يتحجز", "slot_in_past")
                }
                if (s.status != SlotStatus.OPEN) fail("الموعد ${s.startTime} مقفول", "slot_closed")
            }
            slots.zipWithNext().forEach { (a, b) ->
                if (a.endTime != b.startTime) fail("لازم تختار ساعات متتالية في الحجز الواحد", "slots_not_consecutive")
            }
            // السعر من بيانات الملعب: سعر الساعة × عدد الساعات.
            val hours = slots.sumOf { DateTimeUtils.hoursBetween(it.startTime, it.endTime) }
            val booking = Booking(
                id = "bk_${shortId()}", fieldId = field.id, fieldName = field.name, ownerId = field.ownerId,
                playerId = user.uid, playerName = user.name, date = date,
                startTime = slots.first().startTime, endTime = slots.last().endTime,
                slotId = slots.first().id, slotIds = slots.map { it.id },
                bookingCode = CodeGenerator.uniqueCode(d.bookings.map { it.bookingCode }.toSet()),
                amount = field.pricePerHour * hours, status = BookingStatus.CONFIRMED,
                createdAt = now(), updatedAt = now()
            )
            val ids = booking.slotIds.toSet()
            d.copy(
                bookings = d.bookings + booking,
                slots = d.slots.map {
                    if (it.id in ids) it.copy(status = SlotStatus.BOOKED, bookingId = booking.id, updatedAt = now()) else it
                }
            ) to booking
        }.also { Log.i(TAG, "[fake] POST /bookings → ${it.id} code=${it.bookingCode} amount=${it.amount}") }
    }

    override fun observeMyBookings(): Flow<List<Booking>> =
        combine(db, session.session) { d, s ->
            val uid = s?.user?.uid ?: return@combine emptyList()
            d.bookings.filter { it.playerId == uid }
                .sortedWith(compareByDescending<Booking> { it.date }.thenByDescending { it.startTime })
        }.distinctUntilChanged()

    override suspend fun getBooking(bookingId: String): Booking? = db.value.bookings.firstOrNull { it.id == bookingId }

    override suspend fun cancelBooking(bookingId: String) {
        val uid = me().uid
        mutate { d ->
            val b = d.booking(bookingId)
            if (b.playerId != uid) fail("الحجز ده مش بتاعك", "forbidden")
            if (b.status != BookingStatus.CONFIRMED) fail("مينفعش تلغي حجز حالته ${b.status}", "invalid_status")
            if (started(b)) fail("الحجز بدأ أو خلص، مينفعش يتلغي", "booking_started")
            val ids = b.slotIds.ifEmpty { listOf(b.slotId) }.toSet()
            d.withBooking(b.copy(status = BookingStatus.CANCELLED, updatedAt = now())).copy(
                slots = d.slots.map {
                    if (it.id in ids && it.bookingId == b.id) it.copy(status = SlotStatus.OPEN, bookingId = null, updatedAt = now()) else it
                }
            ) to Unit
        }
    }

    override suspend fun openDispute(bookingId: String, reason: String) {
        val uid = me().uid
        mutate { d ->
            val b = d.booking(bookingId)
            if (b.playerId != uid) fail("الحجز ده مش بتاعك", "forbidden")
            if (b.status == BookingStatus.DISPUTED || b.disputeResolution != null) {
                fail("فيه نزاع على الحجز ده بالفعل", "dispute_exists")
            }
            val allowed = b.status == BookingStatus.NO_SHOW || b.status == BookingStatus.COMPLETED ||
                (b.status == BookingStatus.CONFIRMED && started(b))
            if (!allowed) fail("النزاع مسموح بعد بداية ميعاد الحجز بس", "dispute_not_allowed")
            d.withBooking(
                b.copy(
                    status = BookingStatus.DISPUTED, disputeReason = reason.trim().ifBlank { "بدون سبب" },
                    disputeFromStatus = b.status, disputeResolution = null, updatedAt = now()
                )
            ) to Unit
        }
    }

    // ───────────────────────── Owner fields ─────────────────────────

    override fun observeOwnerFields(ownerId: String): Flow<List<Field>> =
        db.map { d -> d.fields.filter { it.ownerId == ownerId } }.distinctUntilChanged()

    override fun newFieldId(): String = "fld_${shortId()}"

    override suspend fun createField(field: Field, fieldId: String?): String {
        val uid = me().uid
        val id = fieldId?.takeIf { it.isNotBlank() } ?: newFieldId()
        return mutate { d ->
            val toSave = field.copy(
                id = id, ownerId = uid,
                area = field.area.ifBlank { field.address.substringBefore("•").trim() },
                // دايمًا pending — المالك مايقدرش يعتمد ملعبه بنفسه.
                status = FieldStatus.PENDING, createdAt = now(), updatedAt = now()
            )
            d.copy(fields = d.fields + toSave) to id
        }
    }

    @Suppress("UNCHECKED_CAST")
    override suspend fun updateField(fieldId: String, updates: Map<String, Any?>) {
        val uid = me().uid
        mutate { d ->
            val f = d.fields.firstOrNull { it.id == fieldId } ?: fail("الملعب غير موجود", "not_found")
            if (f.ownerId != uid) fail("الملعب ده مش بتاعك", "forbidden")
            var u = f
            updates.forEach { (key, value) ->
                u = when (key) {
                    "name" -> u.copy(name = value as? String ?: u.name)
                    "address" -> u.copy(address = value as? String ?: u.address)
                    "area" -> u.copy(area = value as? String ?: u.area)
                    "phone" -> u.copy(phone = value as? String ?: u.phone)
                    "description" -> u.copy(description = value as? String ?: u.description)
                    "surfaceType" -> u.copy(surfaceType = value as? String ?: u.surfaceType)
                    "format" -> u.copy(format = value as? String ?: u.format)
                    "location" -> u.copy(location = value as? GeoPoint)
                    "workingHoursStart" -> u.copy(workingHoursStart = value as? String ?: u.workingHoursStart)
                    "workingHoursEnd" -> u.copy(workingHoursEnd = value as? String ?: u.workingHoursEnd)
                    "pricePerHour" -> u.copy(pricePerHour = (value as? Number)?.toDouble() ?: u.pricePerHour)
                    "amenities" -> u.copy(amenities = value as? List<String> ?: u.amenities)
                    "images" -> u.copy(images = value as? List<String> ?: u.images)
                    else -> u // ownerId / status / id: ممنوع تتغير من المالك
                }
            }
            d.copy(fields = d.fields.map { if (it.id == fieldId) u.copy(updatedAt = now()) else it }) to Unit
        }
    }

    // ───────────────────────── Owner bookings ─────────────────────────

    override fun observeOwnerBookings(ownerId: String): Flow<List<Booking>> =
        db.map { d ->
            d.bookings.filter { it.ownerId == ownerId }
                .sortedWith(compareByDescending<Booking> { it.date }.thenByDescending { it.startTime })
        }.distinctUntilChanged()

    override suspend fun findByBookingCode(ownerId: String, code: String): Booking? {
        val normalized = code.trim().uppercase()
        if (normalized.isEmpty()) return null
        return db.value.bookings.firstOrNull { it.ownerId == ownerId && it.bookingCode == normalized }
    }

    override suspend fun confirmPayment(bookingId: String) = mutate { d ->
        val b = d.booking(bookingId)
        requireOwnerOf(b)
        if (b.status == BookingStatus.CANCELLED) fail("لا يمكن تأكيد دفع حجز ملغي")
        d.withBooking(b.copy(paymentConfirmed = true, updatedAt = now())) to Unit
    }

    override suspend fun markCompleted(bookingId: String) = mutate { d ->
        val b = d.booking(bookingId)
        requireOwnerOf(b)
        if (b.status != BookingStatus.CONFIRMED) fail("لا يمكن إنهاء حجز بحالة ${b.status}")
        if (!started(b)) fail("لا يمكن إنهاء الحجز قبل بداية موعده")
        d.withBooking(b.copy(status = BookingStatus.COMPLETED, updatedAt = now())) to Unit
    }

    override suspend fun markPlayerArrived(bookingId: String) = mutate { d ->
        val b = d.booking(bookingId)
        requireOwnerOf(b)
        if (b.status != BookingStatus.CONFIRMED) fail("لا يمكن تسجيل حضور على حجز بحالة ${b.status}")
        d.withBooking(b.copy(playerArrived = true, updatedAt = now())) to Unit
    }

    override suspend fun markNoShow(bookingId: String, playerId: String) = mutate { d ->
        val b = d.booking(bookingId)
        requireOwnerOf(b)
        if (b.status != BookingStatus.CONFIRMED) fail("لا يمكن تسجيل عدم الحضور على حجز بحالة ${b.status}")
        if (b.playerArrived) fail("اللاعب متسجّل إنه حضر بالفعل")
        if (!started(b)) fail("لا يمكن تسجيل عدم الحضور قبل بداية موعد الحجز", "booking_not_started")
        // playerId من الحجز نفسه (مصدر الحقيقة) مش من الـ UI.
        d.withBooking(b.copy(status = BookingStatus.NO_SHOW, updatedAt = now()))
            .withUser(b.playerId) { it.copy(noShowCount = it.noShowCount + 1) } to Unit
    }.also { Log.i(TAG, "[fake] POST /owner/bookings/$bookingId/no-show") }

    // ───────────────────────── Admin ─────────────────────────

    override fun observeAllFields(): Flow<List<Field>> =
        db.map { d ->
            val order = mapOf(FieldStatus.PENDING to 0, FieldStatus.APPROVED to 1, FieldStatus.REJECTED to 2)
            d.fields.sortedBy { order[it.status] ?: 3 }
        }.distinctUntilChanged()

    private fun setFieldStatus(fieldId: String, status: String) {
        requireAdmin()
        mutate { d ->
            if (d.fields.none { it.id == fieldId }) fail("الملعب غير موجود", "not_found")
            d.copy(fields = d.fields.map { if (it.id == fieldId) it.copy(status = status, updatedAt = now()) else it }) to Unit
        }
    }

    override suspend fun approveField(fieldId: String) = setFieldStatus(fieldId, FieldStatus.APPROVED)

    override suspend fun rejectField(fieldId: String) = setFieldStatus(fieldId, FieldStatus.REJECTED)

    override fun observeDisputes(): Flow<List<Booking>> =
        db.map { d ->
            d.bookings.filter { it.status == BookingStatus.DISPUTED || it.disputeResolution != null }
                .sortedBy { if (it.status == BookingStatus.DISPUTED) 0 else 1 }
        }.distinctUntilChanged()

    override suspend fun resolveDispute(bookingId: String, inFavorOfPlayer: Boolean, note: String) {
        requireAdmin()
        mutate { d ->
            val b = d.booking(bookingId)
            if (b.status != BookingStatus.DISPUTED) fail("الحجز ده مفيش عليه نزاع مفتوح", "no_open_dispute")
            val from = b.disputeFromStatus ?: BookingStatus.NO_SHOW
            val finalStatus = if (inFavorOfPlayer) BookingStatus.COMPLETED else from
            val resolution = note.trim().ifBlank { if (inFavorOfPlayer) "لصالح اللاعب" else "لصالح المالك" }
            var next = d.withBooking(b.copy(status = finalStatus, disputeResolution = resolution, updatedAt = now()))
            // النزاع على غياب واتحل لصالح اللاعب ← الغياب يتشال من العداد.
            if (inFavorOfPlayer && from == BookingStatus.NO_SHOW) {
                next = next.withUser(b.playerId) { it.copy(noShowCount = (it.noShowCount - 1).coerceAtLeast(0)) }
            }
            next to Unit
        }
        Log.i(TAG, "[fake] POST /admin/disputes/$bookingId/resolve favorPlayer=$inFavorOfPlayer")
    }

    private companion object {
        const val TAG = "FakeBackend"
    }
}

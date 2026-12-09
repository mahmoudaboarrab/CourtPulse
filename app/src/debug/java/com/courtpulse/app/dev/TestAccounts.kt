package com.courtpulse.app.dev

import android.util.Log
import com.courtpulse.app.data.model.Booking
import com.courtpulse.app.data.model.BookingCode
import com.courtpulse.app.data.model.BookingStatus
import com.courtpulse.app.data.model.Field
import com.courtpulse.app.data.model.FieldStatus
import com.courtpulse.app.data.model.Slot
import com.courtpulse.app.data.model.SlotStatus
import com.courtpulse.app.util.DateTimeUtils
import com.courtpulse.app.util.SampleImages
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.GeoPoint
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.WriteBatch
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException

/**
 * حسابات الاختبار — نسخة DEBUG فقط (app/src/debug).
 * نسخة app/src/release بنفس الاسم والـ API لكن ENABLED = false، فالـ bypass ده مش بيدخل الـ Production نهائيًا.
 *
 * - أي إيميل بينتهي بـ @example.com بيدخل بالإيميل والباسورد مباشرة (signInWithEmailAndPassword) من غير OTP.
 * - users/{uid} بيتعلّم verified = true عند كل دخول.
 * - الحسابين الأساسيين (user.test / owner.test) بيتعملوا أوتوماتيك أول مرة، ومعاهم بيانات اختبار كاملة (Seed).
 * - أي حساب @example.com جديد: اعمله من Firebase Console ← Authentication ← Add user، وهيدخل بنفس الطريقة.
 */
object TestAccounts {

    const val ENABLED = true
    const val PLAYER_EMAIL = "user.test@example.com"
    const val OWNER_EMAIL = "owner.test@example.com"
    const val DEFAULT_PASSWORD = "Test@12345"

    private const val TEST_EMAIL_DOMAIN = "@example.com"
    private const val TAG = "TestAccounts"
    // 2: صور ملاعب كرة قدم/بادل حقيقية بدل picsum — رفع الرقم بيخلي الـ Seed يتعاد مرة واحدة (نفس الـ IDs، مفيش تكرار).
    private const val SEED_VERSION = 2L
    private const val USERS = "users"
    private const val PLAYER_NAME = "أحمد محمد"

    enum class Role { PLAYER, OWNER }

    fun isTestAccount(email: String): Boolean =
        email.trim().lowercase(Locale.US).endsWith(TEST_EMAIL_DOMAIN)

    /** دخول مباشر لحساب تجريبي. بيرمي استثناء FirebaseAuth لو الباسورد غلط أو Email/Password مش متفعّل. */
    suspend fun signIn(email: String, password: String): Role {
        val normalized = email.trim().lowercase(Locale.US)
        require(isTestAccount(normalized)) { "مش حساب تجريبي: $normalized" }

        val auth = FirebaseAuth.getInstance()
        val db = FirebaseFirestore.getInstance()
        auth.signOut()

        val isSeedAccount = (normalized == PLAYER_EMAIL || normalized == OWNER_EMAIL) &&
            password == DEFAULT_PASSWORD
        if (isSeedAccount) {
            val uid = signInOrCreate(auth, normalized, password)
            if (!isSeeded(db, uid)) {
                seedAll(auth, db)
                auth.signOut()
                auth.signInWithEmailAndPassword(normalized, password).await()
            }
        } else {
            auth.signInWithEmailAndPassword(normalized, password).await()
        }

        val uid = auth.currentUser?.uid ?: error("فشل تسجيل الدخول")
        return markVerified(db, uid, normalized)
    }

    private suspend fun signInOrCreate(auth: FirebaseAuth, email: String, password: String): String =
        try {
            auth.signInWithEmailAndPassword(email, password).await().user?.uid
                ?: error("فشل تسجيل الدخول")
        } catch (e: FirebaseAuthInvalidUserException) {
            createAccount(auth, email, password, original = e)
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            // مع Email Enumeration Protection، الحساب اللي مش موجود بيرجّع نفس خطأ الباسورد الغلط.
            createAccount(auth, email, password, original = e)
        }

    private suspend fun createAccount(
        auth: FirebaseAuth,
        email: String,
        password: String,
        original: Exception
    ): String = try {
        auth.createUserWithEmailAndPassword(email, password).await().user?.uid
            ?: error("فشل إنشاء الحساب")
    } catch (collision: FirebaseAuthUserCollisionException) {
        // الحساب موجود فعلًا → يبقى الباسورد غلط.
        throw original
    }

    private suspend fun isSeeded(db: FirebaseFirestore, uid: String): Boolean = try {
        (db.collection(USERS).document(uid).get().await().getLong("seedVersion") ?: 0L) >= SEED_VERSION
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Could not read seed state (Firestore rules/network) — skipping seed", e)
        true
    }

    private suspend fun markVerified(db: FirebaseFirestore, uid: String, email: String): Role {
        val doc = db.collection(USERS).document(uid)
        return try {
            val snapshot = doc.get().await()
            if (!snapshot.exists()) {
                doc.set(
                    mapOf(
                        "uid" to uid,
                        "name" to email.substringBefore("@"),
                        "phone" to "",
                        "email" to email,
                        "roles" to listOf("player"),
                        "noShowCount" to 0,
                        "verified" to true,
                        "createdAt" to System.currentTimeMillis()
                    )
                ).await()
                Role.PLAYER
            } else {
                doc.set(mapOf("verified" to true), SetOptions.merge()).await()
                val roles = snapshot.get("roles") as? List<*>
                if (roles?.contains("owner") == true) Role.OWNER else Role.PLAYER
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Could not update users/$uid (Firestore rules?)", e)
            if (email == OWNER_EMAIL) Role.OWNER else Role.PLAYER
        }
    }

    // ---------------------------------------------------------------- Seed

    private data class BookingSpec(
        val id: String,
        val fieldIndex: Int,
        val dayOffset: Long,
        val start: String,
        val end: String,
        val code: String,
        val status: String,
        val paid: Boolean,
        val disputeReason: String? = null
    )

    private val bookingSpecs = listOf(
        BookingSpec("seed_booking_1", 0, 1, "21:00", "22:00", "K7M2QX", BookingStatus.CONFIRMED, false),
        BookingSpec("seed_booking_2", 1, 2, "19:00", "20:00", "P4H9TC", BookingStatus.CONFIRMED, false),
        BookingSpec("seed_booking_3", 0, -3, "20:00", "21:00", "R8N3WD", BookingStatus.COMPLETED, true),
        BookingSpec("seed_booking_4", 1, -7, "19:00", "20:00", "Z2F6LB", BookingStatus.NO_SHOW, false),
        BookingSpec("seed_booking_5", 0, -5, "18:00", "19:00", "C5J8VA", BookingStatus.CANCELLED, false),
        BookingSpec(
            "seed_booking_6", 1, -2, "22:00", "23:00", "T3Q7MD", BookingStatus.DISPUTED, false,
            disputeReason = "كنت موجود في الملعب والمالك سجّل غياب بالغلط"
        )
    )

    private suspend fun seedAll(auth: FirebaseAuth, db: FirebaseFirestore) {
        val today = LocalDate.now()
        val now = System.currentTimeMillis()

        // 1) صاحب الملعب: البروفايل + 3 ملاعب + المواعيد (بصلاحية حساب المالك).
        val ownerUid = signInOrCreate(auth, OWNER_EMAIL, DEFAULT_PASSWORD)
        val fields = seedFields(ownerUid, now)
        val ownerBatch = db.batch()
        ownerBatch.set(
            db.collection(USERS).document(ownerUid),
            mapOf(
                "uid" to ownerUid,
                "name" to "كابتن خالد السيد",
                "phone" to "01000000002",
                "email" to OWNER_EMAIL,
                "roles" to listOf("owner", "player"),
                "noShowCount" to 0,
                "photoUrl" to SampleImages.OWNER_AVATAR,
                "verified" to true,
                "seedVersion" to SEED_VERSION,
                "createdAt" to now
            ),
            SetOptions.merge()
        )
        fields.forEach { ownerBatch.set(db.collection("fields").document(it.id), it) }
        buildSlots(fields, today, now).forEach { ownerBatch.set(db.collection("slots").document(it.id), it) }
        commitSafely(ownerBatch, "owner data")

        // 2) اللاعب: البروفايل + الحجوزات (سابقة وجاية) + أكواد الحجز (بصلاحية حساب اللاعب).
        val playerUid = signInOrCreate(auth, PLAYER_EMAIL, DEFAULT_PASSWORD)
        val playerBatch = db.batch()
        playerBatch.set(
            db.collection(USERS).document(playerUid),
            mapOf(
                "uid" to playerUid,
                "name" to PLAYER_NAME,
                "phone" to "01000000001",
                "email" to PLAYER_EMAIL,
                "roles" to listOf("player"),
                "noShowCount" to 1,
                "photoUrl" to SampleImages.PLAYER_AVATAR,
                "verified" to true,
                "seedVersion" to SEED_VERSION,
                "createdAt" to now
            ),
            SetOptions.merge()
        )
        bookingSpecs.forEach { spec ->
            val field = fields[spec.fieldIndex]
            val date = DateTimeUtils.formatDate(today.plusDays(spec.dayOffset))
            val booking = Booking(
                id = spec.id,
                fieldId = field.id,
                ownerId = ownerUid,
                playerId = playerUid,
                playerName = PLAYER_NAME,
                date = date,
                startTime = spec.start,
                endTime = spec.end,
                slotId = DateTimeUtils.buildSlotId(field.id, date, spec.start),
                bookingCode = spec.code,
                amount = field.pricePerHour,
                paymentConfirmed = spec.paid,
                status = spec.status,
                disputeReason = spec.disputeReason,
                createdAt = now,
                updatedAt = now
            )
            playerBatch.set(db.collection("bookings").document(spec.id), booking)
            playerBatch.set(
                db.collection("booking_codes").document(spec.code),
                BookingCode(code = spec.code, bookingId = spec.id, createdAt = now)
            )
        }
        commitSafely(playerBatch, "player data")
    }

    private suspend fun commitSafely(batch: WriteBatch, label: String) {
        try {
            batch.commit().await()
            Log.i(TAG, "Seeded $label")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Seeding $label failed (check Firestore rules)", e)
        }
    }

    private fun seedFields(ownerUid: String, now: Long): List<Field> = listOf(
        Field(
            id = "seed_field_five",
            ownerId = ownerUid,
            name = "ملعب الكابتن – خماسي",
            address = "المعادي • شارع 9",
            description = "ملعب كرة قدم خماسي بنجيل صناعي حديث وإضاءة ليلية.",
            surfaceType = "نجيل صناعي",
            location = GeoPoint(29.9602, 31.2569),
            workingHoursStart = "16:00",
            workingHoursEnd = DateTimeUtils.END_OF_DAY_TIME,
            pricePerHour = 250.0,
            images = SampleImages.fieldPhotos("owner-five", 3),
            amenities = listOf("إضاءة ليلية", "دُش", "باركنج"),
            status = FieldStatus.APPROVED,
            createdAt = now,
            updatedAt = now
        ),
        Field(
            id = "seed_field_seven",
            ownerId = ownerUid,
            name = "ملعب الكابتن – سباعي",
            address = "مدينة نصر • عباس العقاد",
            description = "ملعب سباعي مناسب للدوريات والمباريات الودية.",
            surfaceType = "نجيل صناعي",
            location = GeoPoint(30.0561, 31.3301),
            workingHoursStart = "16:00",
            workingHoursEnd = DateTimeUtils.END_OF_DAY_TIME,
            pricePerHour = 320.0,
            images = SampleImages.fieldPhotos("owner-seven", 3),
            amenities = listOf("إضاءة ليلية", "كافيتيريا"),
            status = FieldStatus.APPROVED,
            createdAt = now,
            updatedAt = now
        ),
        Field(
            id = "seed_field_padel",
            ownerId = ownerUid,
            name = "ملعب الكابتن – بادل",
            address = "التجمع الخامس • التسعين الشمالي",
            description = "ملعب بادل جديد — لسه مستني الاعتماد (pending) عشان نختبر الحالة دي.",
            surfaceType = "نجيل صناعي للبادل",
            location = GeoPoint(30.0074, 31.4913),
            workingHoursStart = "10:00",
            workingHoursEnd = "23:00",
            pricePerHour = 400.0,
            images = SampleImages.fieldPhotos("owner-padel", 3),
            amenities = listOf("باركنج"),
            status = FieldStatus.PENDING,
            createdAt = now,
            updatedAt = now
        )
    )

    private fun buildSlots(fields: List<Field>, today: LocalDate, now: Long): Collection<Slot> {
        val slots = linkedMapOf<String, Slot>()
        fields.filter { it.status == FieldStatus.APPROVED }.forEach { field ->
            for (offset in 0L..2L) {
                val date = DateTimeUtils.formatDate(today.plusDays(offset))
                for (hour in 17..23) {
                    val start = String.format(Locale.US, "%02d:00", hour)
                    val end = if (hour == 23) DateTimeUtils.END_OF_DAY_TIME else String.format(Locale.US, "%02d:00", hour + 1)
                    val id = DateTimeUtils.buildSlotId(field.id, date, start)
                    slots[id] = Slot(
                        id = id,
                        fieldId = field.id,
                        date = date,
                        startTime = start,
                        endTime = end,
                        status = if (offset == 2L && hour == 17) SlotStatus.CLOSED else SlotStatus.OPEN,
                        createdAt = now,
                        updatedAt = now
                    )
                }
            }
        }
        bookingSpecs.forEach { spec ->
            val field = fields[spec.fieldIndex]
            val date = DateTimeUtils.formatDate(today.plusDays(spec.dayOffset))
            val id = DateTimeUtils.buildSlotId(field.id, date, spec.start)
            slots[id] = Slot(
                id = id,
                fieldId = field.id,
                date = date,
                startTime = spec.start,
                endTime = spec.end,
                status = SlotStatus.BOOKED,
                bookingId = spec.id,
                createdAt = now,
                updatedAt = now
            )
        }
        return slots.values
    }
}

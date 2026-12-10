package com.courtpulse.app.data.fake

import com.courtpulse.app.data.model.Booking
import com.courtpulse.app.data.model.BookingStatus
import com.courtpulse.app.data.model.Field
import com.courtpulse.app.data.model.FieldStatus
import com.courtpulse.app.data.model.GeoPoint
import com.courtpulse.app.data.model.Slot
import com.courtpulse.app.data.model.SlotStatus
import com.courtpulse.app.data.model.User
import com.courtpulse.app.data.model.UserRole
import com.courtpulse.app.services.CodeGenerator
import com.courtpulse.app.util.DateTimeUtils
import com.courtpulse.app.util.SampleImages
import java.time.LocalDate
import java.util.Locale

/** كل بيانات الـ FakeBackend (بتتحفظ JSON في filesDir/fake_backend.json). */
data class FakeDb(
    val seedDate: String = "",
    val users: List<User> = emptyList(),
    val fields: List<Field> = emptyList(),
    val slots: List<Slot> = emptyList(),
    val bookings: List<Booking> = emptyList()
)

/** حسابات الاختبار (الـ OTP لأي رقم = 123456). */
object FakeAccounts {
    const val FAKE_OTP = "123456"

    data class Account(val uid: String, val label: String, val phone: String, val role: String)

    val PLAYER_1 = Account("u_player1", "لاعب 1 (أحمد)", "01000000001", UserRole.PLAYER)
    val PLAYER_2 = Account("u_player2", "لاعب 2 (محمود)", "01000000002", UserRole.PLAYER)
    val OWNER_1 = Account("u_owner1", "مالك 1 (سامح)", "01100000001", UserRole.OWNER)
    val OWNER_2 = Account("u_owner2", "مالك 2 (هشام)", "01100000002", UserRole.OWNER)
    val ADMIN = Account("u_admin", "أدمن", "01200000000", UserRole.ADMIN)

    val all = listOf(PLAYER_1, PLAYER_2, OWNER_1, OWNER_2, ADMIN)
}

/**
 * Seed بيتولد بالنسبة لتاريخ النهارده (Africa/Cairo) عشان المواعيد تفضل من النهارده لـ 7 أيام قدام.
 * بيغطي: ملاعب approved/pending/rejected، slots open/booked/closed وبعضها عدّى، وحجوزات
 * قادمة/منتهية/ملغية/غياب/نزاع مفتوح/نزاع محلول (لصالح المالك ولصالح اللاعب).
 */
object FakeSeed {

    private const val FIRST_HOUR = 10
    private const val LAST_HOUR = 23 // آخر موعد 23:00 – 24:00

    fun build(today: LocalDate): FakeDb {
        val now = System.currentTimeMillis()
        val a = FakeAccounts

        val users = listOf(
            // noShowCount متسق مع الحجوزات تحت: لاعب 1 عليه نزاع مفتوح على غياب (+1)،
            // لاعب 2 عليه غياب + نزاع اتحل لصالح المالك (+2).
            User(a.PLAYER_1.uid, "أحمد محمد", a.PLAYER_1.phone, roles = listOf(UserRole.PLAYER), noShowCount = 1, createdAt = now),
            User(a.PLAYER_2.uid, "محمود علي", a.PLAYER_2.phone, roles = listOf(UserRole.PLAYER), noShowCount = 2, createdAt = now),
            User(a.OWNER_1.uid, "كابتن سامح", a.OWNER_1.phone, roles = listOf(UserRole.OWNER), createdAt = now),
            User(a.OWNER_2.uid, "كابتن هشام", a.OWNER_2.phone, roles = listOf(UserRole.OWNER), createdAt = now),
            User(a.ADMIN.uid, "مدير النظام", a.ADMIN.phone, roles = listOf(UserRole.ADMIN), createdAt = now)
        )

        fun field(
            id: String, owner: String, name: String, area: String, address: String, format: String,
            surface: String, price: Double, status: String, slug: String, photos: Int,
            rating: Double, reviews: Int, amenities: List<String>, description: String
        ) = Field(
            id = id, ownerId = owner, name = name, address = address, area = area,
            phone = "0225550000", description = description, surfaceType = surface, format = format,
            location = GeoPoint(30.05, 31.23),
            workingHoursStart = "%02d:00".format(Locale.US, FIRST_HOUR), workingHoursEnd = "24:00",
            pricePerHour = price, images = SampleImages.fieldPhotos(slug, photos), amenities = amenities,
            rating = rating, reviewsCount = reviews, status = status, createdAt = now, updatedAt = now
        )

        val arena = field(
            "field_arena_alpha", a.OWNER_1.uid, "ملعب أرينا ألفا", "الزمالك", "الزمالك • شارع نادي النيل الرياضي",
            "5 ضد 5", "نجيل صناعي", 250.0, FieldStatus.APPROVED, "arena-alpha", 4, 4.9, 128,
            listOf("إضاءة ليلية", "دُش", "باركنج", "كافيتيريا"),
            "ملعب خماسي بنجيل صناعي حديث وإضاءة ليلية قوية، مناسب للمباريات الودية والدوريات."
        )
        val apex = field(
            "field_apex_rooftop", a.OWNER_1.uid, "ملعب أبيكس روف توب", "المعادي", "المعادي • شارع 9",
            "7 ضد 7", "نجيل صناعي", 320.0, FieldStatus.APPROVED, "apex-rooftop", 3, 4.8, 94,
            listOf("إضاءة ليلية", "دُش", "كافيتيريا"), "ملعب سباعي فوق السطح بإطلالة مميزة وتهوية ممتازة."
        )
        val metro = field(
            "field_metro_dome", a.OWNER_2.uid, "ملعب مترو دوم", "التجمع الخامس", "التجمع الخامس • التسعين الشمالي",
            "11 ضد 11", "نجيل طبيعي", 400.0, FieldStatus.APPROVED, "metro-dome", 5, 4.7, 61,
            listOf("إضاءة ليلية", "باركنج"), "ملعب كامل بنجيل طبيعي، مناسب للمباريات الكبيرة."
        )
        val nasr = field(
            "field_nasr_stars", a.OWNER_2.uid, "ملعب نجوم نصر", "مدينة نصر", "مدينة نصر • عباس العقاد",
            "5 ضد 5", "ترتان", 220.0, FieldStatus.APPROVED, "nasr-stars", 3, 4.5, 37,
            listOf("إضاءة ليلية", "باركنج"), "ملعب خماسي اقتصادي قريب من المواصلات."
        )
        val pending1 = field(
            "field_pending_shorouk", a.OWNER_1.uid, "ملعب الشروق الجديد", "الشروق", "الشروق • المنطقة الأولى",
            "5 ضد 5", "نجيل صناعي", 300.0, FieldStatus.PENDING, "shorouk", 0, 0.0, 0,
            listOf("إضاءة ليلية"), "ملعب جديد في انتظار اعتماد الأدمن."
        )
        val pending2 = field(
            "field_pending_rehab", a.OWNER_2.uid, "ملعب الرحاب سبورت", "الرحاب", "الرحاب • بوابة 6",
            "7 ضد 7", "نجيل صناعي", 350.0, FieldStatus.PENDING, "rehab", 0, 0.0, 0,
            listOf("باركنج"), "في انتظار الاعتماد."
        )
        val rejected = field(
            "field_rejected_bridge", a.OWNER_1.uid, "ملعب الكوبري", "شبرا", "شبرا • تحت الكوبري",
            "5 ضد 5", "أسفلت", 150.0, FieldStatus.REJECTED, "bridge", 0, 0.0, 0,
            emptyList(), "اترفض (بيانات ناقصة)."
        )
        val fields = listOf(arena, apex, metro, nasr, pending1, pending2, rejected)
        val approved = listOf(arena, apex, metro, nasr)

        fun date(offset: Long) = DateTimeUtils.formatDate(today.plusDays(offset))
        fun hh(hour: Int) = if (hour >= 24) "24:00" else "%02d:00".format(Locale.US, hour)

        // Slots: كل ملعب معتمد، من النهارده لـ 6 أيام قدام (7 أيام)، كل ساعة من 10:00 لـ 24:00.
        // ساعات النهارده اللي بدأت "عدّت" تلقائيًا (بتظهر مقفولة ومينفعش تتحجز).
        val slots = mutableListOf<Slot>()
        approved.forEach { f ->
            for (offset in 0L..6L) {
                for (hour in FIRST_HOUR..LAST_HOUR) {
                    val d = date(offset)
                    val start = hh(hour)
                    slots += Slot(
                        id = DateTimeUtils.buildSlotId(f.id, d, start), fieldId = f.id, date = d,
                        startTime = start, endTime = hh(hour + 1),
                        // موعد مقفول من المالك (closed) لكل ملعب بعد بكرة الساعة 10.
                        status = if (offset == 2L && hour == FIRST_HOUR) SlotStatus.CLOSED else SlotStatus.OPEN,
                        createdAt = now, updatedAt = now
                    )
                }
            }
        }

        val codes = mutableSetOf<String>()
        val bookings = mutableListOf<Booking>()
        val playerNames = users.associate { it.uid to it.name }

        fun book(
            id: String, f: Field, playerUid: String, offset: Long, startHour: Int, hours: Int, status: String,
            paid: Boolean = false, disputeReason: String? = null, disputeFrom: String? = null, resolution: String? = null
        ) {
            val d = date(offset)
            val slotIds = (startHour until startHour + hours).map { DateTimeUtils.buildSlotId(f.id, d, hh(it)) }
            val code = CodeGenerator.uniqueCode(codes).also { codes += it }
            bookings += Booking(
                id = id, fieldId = f.id, fieldName = f.name, ownerId = f.ownerId, playerId = playerUid,
                playerName = playerNames[playerUid].orEmpty(), date = d, startTime = hh(startHour),
                endTime = hh(startHour + hours), slotId = slotIds.first(), slotIds = slotIds, bookingCode = code,
                // السعر من بيانات الملعب: سعر الساعة × عدد الساعات.
                amount = f.pricePerHour * hours, paymentConfirmed = paid, status = status,
                disputeReason = disputeReason, disputeFromStatus = disputeFrom, disputeResolution = resolution,
                createdAt = now, updatedAt = now
            )
            // الحجوزات المؤكدة أو اللي ليها نتيجة بتقفل الـ slots بتاعتها (الملغي بيسيبها open).
            if (status != BookingStatus.CANCELLED) {
                slotIds.forEach { sid ->
                    val i = slots.indexOfFirst { it.id == sid }
                    if (i >= 0) slots[i] = slots[i].copy(status = SlotStatus.BOOKED, bookingId = id)
                }
            }
        }

        val p1 = a.PLAYER_1.uid
        val p2 = a.PLAYER_2.uid
        // قادمة
        book("bk_upcoming_p1", arena, p1, 1, 19, 2, BookingStatus.CONFIRMED)
        book("bk_upcoming_p2", metro, p2, 2, 20, 1, BookingStatus.CONFIRMED)
        // النهارده الصبح (وقتها عدّى، لسه confirmed) ← المالك 1 يقدر يسجّل غياب
        book("bk_today_past_p2", arena, p2, 0, 10, 1, BookingStatus.CONFIRMED)
        // امبارح (خلص ولسه confirmed) ← المالك 1 يقدر يسجّل غياب، أو اللاعب 1 يفتح نزاع
        book("bk_yesterday_p1", apex, p1, -1, 20, 1, BookingStatus.CONFIRMED)
        // منتهية
        book("bk_completed_p1", nasr, p1, -3, 18, 1, BookingStatus.COMPLETED, paid = true)
        // ملغية
        book("bk_cancelled_p1", metro, p1, 3, 21, 1, BookingStatus.CANCELLED)
        // غياب (اللاعب 2 يقدر يفتح نزاع عليه)
        book("bk_noshow_p2", nasr, p2, -2, 19, 1, BookingStatus.NO_SHOW)
        // نزاع مفتوح (الأدمن يحله)
        book(
            "bk_dispute_open_p1", arena, p1, -4, 21, 1, BookingStatus.DISPUTED,
            disputeReason = "أنا كنت موجود والمالك سجّل غياب بالغلط", disputeFrom = BookingStatus.NO_SHOW
        )
        // نزاع محلول لصالح المالك (فضل غياب)
        book(
            "bk_dispute_resolved_owner_p2", apex, p2, -5, 18, 1, BookingStatus.NO_SHOW,
            disputeReason = "وصلت متأخر 10 دقايق بس", disputeFrom = BookingStatus.NO_SHOW,
            resolution = "لصالح المالك: الكاميرات أكدت عدم الحضور"
        )
        // نزاع محلول لصالح اللاعب (اتحول completed واتشال الغياب)
        book(
            "bk_dispute_resolved_player_p1", metro, p1, -6, 20, 1, BookingStatus.COMPLETED, paid = true,
            disputeReason = "دفعت واتلعبت الماتش", disputeFrom = BookingStatus.NO_SHOW,
            resolution = "لصالح اللاعب: الدفع متسجّل"
        )

        return FakeDb(
            seedDate = DateTimeUtils.formatDate(today),
            users = users,
            fields = fields,
            slots = slots,
            bookings = bookings
        )
    }
}

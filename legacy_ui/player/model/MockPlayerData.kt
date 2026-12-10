package com.courtpulse.app.player.model

import com.courtpulse.app.util.SampleImages
import com.courtpulse.app.util.DateTimeUtils
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale

/**
 * بيانات تجريبية (Mock) لعرض شاشات Player فقط.
 * TODO(Backend): استبدال كل الاستخدامات ببيانات حقيقية من Firestore عبر ViewModels الخاصة بـ Player.
 * لا يوجد أي اتصال بـ Firebase هنا.
 */
object MockPlayerData {

    val areas = listOf("الكل", "الزمالك", "المعادي", "التجمع الخامس", "مدينة نصر")

    val priceRanges = listOf("أي سعر", "أقل من 300 ج.م", "300 – 400 ج.م", "أكثر من 400 ج.م")

    val fields = listOf(
        PlayerFieldUi(
            id = "field_arena_alpha",
            name = "ملعب أرينا ألفا",
            area = "الزمالك",
            address = "الزمالك • شارع نادي النيل الرياضي",
            format = "5 ضد 5",
            surfaceType = "نجيل صناعي",
            rating = 4.9,
            reviewsCount = 128,
            pricePerHour = 250,
            amenities = listOf("إضاءة ليلية", "دُش", "باركنج", "كافيتيريا"),
            photosCount = 4,
            imageUrls = SampleImages.fieldPhotos("arena-alpha", 4),
            isAvailableNow = true,
            description = "ملعب خماسي بنجيل صناعي حديث وإضاءة ليلية قوية، مناسب للمباريات الودية والدوريات.",
            isFavorite = true
        ),
        PlayerFieldUi(
            id = "field_apex_rooftop",
            name = "ملعب أبيكس روف توب",
            area = "المعادي",
            address = "المعادي • شارع 9",
            format = "7 ضد 7",
            surfaceType = "نجيل صناعي",
            rating = 4.8,
            reviewsCount = 94,
            pricePerHour = 320,
            amenities = listOf("إضاءة ليلية", "دُش", "كافيتيريا"),
            photosCount = 3,
            imageUrls = SampleImages.fieldPhotos("apex-rooftop", 3),
            isAvailableNow = true,
            description = "ملعب سباعي فوق السطح بإطلالة مميزة وتهوية ممتازة.",
            isFavorite = true
        ),
        PlayerFieldUi(
            id = "field_metro_dome",
            name = "ملعب مترو دوم",
            area = "التجمع الخامس",
            address = "التجمع الخامس • التسعين الشمالي",
            format = "11 ضد 11",
            surfaceType = "نجيل طبيعي",
            rating = 4.7,
            reviewsCount = 61,
            pricePerHour = 400,
            amenities = listOf("إضاءة ليلية", "باركنج"),
            photosCount = 5,
            imageUrls = SampleImages.fieldPhotos("metro-dome", 5),
            isAvailableNow = false,
            description = "ملعب كامل بنجيل طبيعي، مناسب للمباريات الكبيرة."
        ),
        PlayerFieldUi(
            id = "field_nasr_stars",
            name = "ملعب نجوم نصر",
            area = "مدينة نصر",
            address = "مدينة نصر • عباس العقاد",
            format = "5 ضد 5",
            surfaceType = "ترتان",
            rating = 4.5,
            reviewsCount = 37,
            pricePerHour = 220,
            amenities = listOf("إضاءة ليلية", "باركنج"),
            photosCount = 3,
            imageUrls = SampleImages.fieldPhotos("nasr-stars", 3),
            isAvailableNow = true,
            description = "ملعب خماسي اقتصادي قريب من المواصلات."
        )
    )

    /**
     * إصلاح: الأيام كانت ثابتة (8–14 ديسمبر 2026)، فبعد كام يوم الشاشة كانت بتعرض أيام فاتت
     * وتسمح بحجزها. دلوقتي 7 أيام تبدأ من النهارده.
     */
    private val arabicDayNames = mapOf(
        DayOfWeek.SATURDAY to "السبت",
        DayOfWeek.SUNDAY to "الأحد",
        DayOfWeek.MONDAY to "الإثنين",
        DayOfWeek.TUESDAY to "الثلاثاء",
        DayOfWeek.WEDNESDAY to "الأربعاء",
        DayOfWeek.THURSDAY to "الخميس",
        DayOfWeek.FRIDAY to "الجمعة"
    )
    private val arabicMonthNames = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    val days: List<PlayerDayUi>
        get() {
            val today = DateTimeUtils.todayCairo()
            return (0L until 7L).map { offset ->
                val date = today.plusDays(offset)
                PlayerDayUi(
                    id = DateTimeUtils.formatDate(date),
                    dayName = arabicDayNames.getValue(date.dayOfWeek),
                    dayNumber = "%02d".format(Locale.US, date.dayOfMonth),
                    monthName = arabicMonthNames[date.monthValue - 1]
                )
            }
        }

    /** مواعيد تجريبية، بعضها محجوز (isAvailable = false) لعرض حالة القفل. */
    fun slotsFor(dayId: String): List<PlayerSlotUi> {
        val lockedHours = when (dayId.takeLast(1).toIntOrNull()?.rem(3)) {
            0 -> setOf(18, 20)
            1 -> setOf(19, 22)
            else -> setOf(21)
        }
        return (17..23).map { hour ->
            // Locale.US: من غيره الأرقام ممكن تطلع هندي (٠١٧) على موبايل لغته عربي وتبوظ الـ slot id.
            val start = "%02d:00".format(Locale.US, hour)
            val end = if (hour == 23) "24:00" else "%02d:00".format(Locale.US, hour + 1)
            PlayerSlotUi(
                id = "${dayId}_$start",
                startTime = start,
                endTime = end,
                // إصلاح: ساعات النهارده اللي بدأت خلاص مابقتش قابلة للحجز.
                isAvailable = hour !in lockedHours && !isPastSlot(dayId, start)
            )
        }
    }

    val bookings = listOf(
        PlayerBookingUi(
            id = "b1",
            fieldId = "field_arena_alpha",
            fieldName = "ملعب أرينا ألفا",
            area = "الزمالك",
            dateLabel = "الثلاثاء 08 ديسمبر",
            timeRange = "21:00 – 22:00",
            bookingCode = "K7M2QX",
            amount = 250,
            status = PlayerBookingStatus.Upcoming
        ),
        PlayerBookingUi(
            id = "b2",
            fieldId = "field_nasr_stars",
            fieldName = "ملعب نجوم نصر",
            area = "مدينة نصر",
            dateLabel = "الجمعة 11 ديسمبر",
            timeRange = "19:00 – 20:00",
            bookingCode = "P4H9TC",
            amount = 220,
            status = PlayerBookingStatus.Upcoming
        ),
        PlayerBookingUi(
            id = "b3",
            fieldId = "field_apex_rooftop",
            fieldName = "ملعب أبيكس روف توب",
            area = "المعادي",
            dateLabel = "الخميس 03 ديسمبر",
            timeRange = "20:00 – 21:00",
            bookingCode = "R8N3WD",
            amount = 320,
            status = PlayerBookingStatus.Completed
        ),
        PlayerBookingUi(
            id = "b4",
            fieldId = "field_metro_dome",
            fieldName = "ملعب مترو دوم",
            area = "التجمع الخامس",
            dateLabel = "الأحد 29 نوفمبر",
            timeRange = "19:00 – 20:00",
            bookingCode = "Z2F6LB",
            amount = 400,
            status = PlayerBookingStatus.NoShow
        )
    )

    val profile = PlayerProfileUi(
        name = "أحمد محمد",
        email = "user.test@example.com",
        phone = "01000000001",
        noShowCount = 1,
        avatarUrl = SampleImages.PLAYER_AVATAR
    )

    /** "الخميس 10 ديسمبر" من yyyy-MM-dd. */
    fun dateLabel(dayId: String): String = runCatching {
        val d = DateTimeUtils.parseDate(dayId)
        "${arabicDayNames.getValue(d.dayOfWeek)} ${"%02d".format(Locale.US, d.dayOfMonth)} ${arabicMonthNames[d.monthValue - 1]}"
    }.getOrDefault(dayId)

    private fun isPastSlot(dayId: String, startTime: String): Boolean =
        runCatching { DateTimeUtils.isInPast(dayId, startTime) }.getOrDefault(false)

    fun field(fieldId: String): PlayerFieldUi = fields.firstOrNull { it.id == fieldId } ?: fields.first()

    fun day(dayId: String): PlayerDayUi = days.firstOrNull { it.id == dayId } ?: days.first()

    fun booking(bookingId: String): PlayerBookingUi =
        bookings.firstOrNull { it.id == bookingId } ?: bookings.first()
}

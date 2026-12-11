package com.courtpulse.app.data.fake

import androidx.room.withTransaction
import com.courtpulse.app.core.AppClock
import com.courtpulse.app.core.TimeUtils
import com.courtpulse.app.data.auth.PasswordHasher
import com.courtpulse.app.data.db.AppDatabase
import com.courtpulse.app.data.db.BookingEntity
import com.courtpulse.app.data.db.CourtEntity
import com.courtpulse.app.data.db.EventLogEntity
import com.courtpulse.app.data.db.FavoriteEntity
import com.courtpulse.app.data.db.NoShowReportEntity
import com.courtpulse.app.data.db.RatingEntity
import com.courtpulse.app.data.db.UserEntity
import com.courtpulse.app.domain.Area
import com.courtpulse.app.domain.BookingStatus
import com.courtpulse.app.domain.ReportStatus
import com.courtpulse.app.domain.Surface
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

/**
 * Seeds the fake backend on first launch (and after Dev Tools → reset).
 * Slots are not stored: every court has bookable hours [openHour, closeHour) for every day,
 * and the booking screen offers the next 14 days.
 */
@Singleton
class DatabaseSeeder @Inject constructor(
    private val db: AppDatabase,
    private val clock: AppClock,
) {
    private val mutex = Mutex()

    /** First launch: seeds everything. Later launches: only repairs seeded accounts left over from pre-v3 data. */
    suspend fun ensureSeeded() = mutex.withLock {
        if (db.users().count() == 0) seedInternal() else upgradeLegacySeedAccounts()
    }

    suspend fun seed() = mutex.withLock { seedInternal() }

    /**
     * Data from before v3 (OTP-only sign-in): the 2→3 migration leaves the seeded accounts with no
     * password and their old e-mails, so nobody could sign in. Gives each one the seed e-mail
     * (when free) plus the test login. Accounts that already have a password are never touched.
     */
    private suspend fun upgradeLegacySeedAccounts() = db.withTransaction {
        for (seed in USERS) {
            val current = db.users().get(seed.id) ?: continue
            if (current.passwordHash != null) continue
            val holder = db.users().byEmail(seed.email)
            val emailFree = holder == null || holder.id == seed.id
            upgradeLegacySeed(current, seed, emailFree, PasswordHasher.hash(TEST_LOGIN_SECRET))?.let { db.users().update(it) }
        }
    }

    private suspend fun seedInternal() = db.withTransaction {
        val now = clock.now()
        // Every seeded account signs in with e-mail + TEST_LOGIN_SECRET (player@test.com / owner@test.com).
        USERS.forEach {
            db.users().insert(
                it.copy(
                    createdAt = now, passwordHash = PasswordHasher.hash(TEST_LOGIN_SECRET),
                    emailVerified = true, avatarPromptDone = true,
                ),
            )
        }
        val ids = COURTS.map { db.courts().insert(it) }
        val champions = ids[0]
        val alpha = ids[1]

        val today = TimeUtils.today(now)
        val usedCodes = mutableSetOf<String>()
        val rnd = Random(now)
        fun code(fixed: String? = null): String {
            if (fixed != null && usedCodes.add(fixed)) return fixed
            while (true) {
                val c = rnd.nextInt(0, 1_000_000).toString().padStart(6, '0')
                if (usedCodes.add(c)) return c
            }
        }

        suspend fun booking(
            courtId: Long, player: String, date: LocalDate, slot: Int, status: BookingStatus,
            fixedCode: String? = null, price: Int = 250,
        ): Long {
            val start = TimeUtils.slotStart(date, slot)
            return db.bookings().insert(
                BookingEntity(
                    code = code(fixedCode), courtId = courtId, playerId = player, date = date.toString(), slotId = slot,
                    startAt = start, price = price, status = status.name,
                    activeLock = if (status == BookingStatus.CANCELLED) null else 1,
                    createdAt = start - 2 * TimeUtils.DAY_MS,
                    confirmedAt = if (status == BookingStatus.ATTENDED) start + 10 * TimeUtils.MINUTE_MS else null,
                    cancelledAt = if (status == BookingStatus.CANCELLED) start - 6 * TimeUtils.HOUR_MS else null,
                    reminderSent = start <= now,
                ),
            )
        }

        // Upcoming slots at "ملعب الأبطال" (16:00 → 02:00), starting ≥ 1h from now.
        val upcoming = generateSequence(today) { it.plusDays(1) }.take(4)
            .flatMap { d -> (16 until 26).asSequence().map { d to it } }
            .filter { (d, s) -> TimeUtils.slotStart(d, s) > now + TimeUtils.HOUR_MS }
            .take(4).toList()
        booking(champions, AHMED, upcoming[0].first, upcoming[0].second, BookingStatus.CONFIRMED, "849201")
        booking(champions, KARIM, upcoming[1].first, upcoming[1].second, BookingStatus.CONFIRMED, "731045")
        booking(champions, OMAR, upcoming[3].first, upcoming[3].second, BookingStatus.CONFIRMED)
        // Far enough ahead for a free cancellation.
        booking(champions, AHMED, today.plusDays(3), 20, BookingStatus.CONFIRMED)
        booking(alpha, AHMED, today.plusDays(5), 19, BookingStatus.CONFIRMED, price = 250)

        // Past: yesterday 23:00 CONFIRMED → owner can report a no-show right away.
        booking(champions, OMAR, today.minusDays(1), 23, BookingStatus.CONFIRMED)
        // Attended (not yet rated) → Ahmed can rate.
        booking(champions, AHMED, today.minusDays(1), 20, BookingStatus.ATTENDED, "502318")
        booking(champions, OMAR, today.minusDays(1), 21, BookingStatus.CANCELLED)
        // Attended + rated.
        val rated = booking(champions, OMAR, today.minusDays(3), 22, BookingStatus.ATTENDED)
        db.misc().insertRating(RatingEntity(bookingId = rated, courtId = champions, playerId = OMAR, stars = 5, comment = "ملعب ممتاز والنجيل نضيف", createdAt = now - 2 * TimeUtils.DAY_MS))
        val ahmedAlpha = booking(alpha, AHMED, today.minusDays(4), 21, BookingStatus.ATTENDED)
        db.misc().insertRating(RatingEntity(bookingId = ahmedAlpha, courtId = alpha, playerId = AHMED, stars = 4, comment = null, createdAt = now - 3 * TimeUtils.DAY_MS))

        // Karim: 2 / 3 strikes. Strike 1 at Arena Alpha (no owner), strike 2 at Champions with a pending objection.
        val k1 = booking(alpha, KARIM, today.minusDays(6), 21, BookingStatus.NO_SHOW)
        val k1At = TimeUtils.slotStart(today.minusDays(6), 21) + 40 * TimeUtils.MINUTE_MS
        db.noShows().insert(NoShowReportEntity(bookingId = k1, courtId = alpha, playerId = KARIM, ownerId = null, note = "لم يحضر ولم يرد على الهاتف", createdAt = k1At, status = ReportStatus.ACTIVE.name, strikeNumber = 1))
        db.noShows().log(EventLogEntity(userId = KARIM, bookingId = k1, type = "NO_SHOW_REPORTED", details = "لم يحضر ولم يرد على الهاتف", at = k1At))

        val k2 = booking(champions, KARIM, today.minusDays(2), 20, BookingStatus.NO_SHOW)
        val k2At = TimeUtils.slotStart(today.minusDays(2), 20) + 35 * TimeUtils.MINUTE_MS
        val objAt = k2At + 2 * TimeUtils.HOUR_MS
        db.noShows().insert(
            NoShowReportEntity(
                bookingId = k2, courtId = champions, playerId = KARIM, ownerId = OWNER, note = "الملعب كان فاضي طول الساعة",
                createdAt = k2At, status = ReportStatus.OBJECTION_PENDING.name, strikeNumber = 2,
                objectionNote = "كنت موجود ووصلت متأخر 10 دقايق بس، وكلمت الكابتن على الباب", objectionAt = objAt,
            ),
        )
        db.noShows().log(EventLogEntity(userId = OWNER, bookingId = k2, type = "NO_SHOW_REPORTED", details = "الملعب كان فاضي طول الساعة", at = k2At))
        db.noShows().log(EventLogEntity(userId = KARIM, bookingId = k2, type = "OBJECTION", details = "كنت موجود ووصلت متأخر 10 دقايق بس، وكلمت الكابتن على الباب", at = objAt))

        db.courts().addFavorite(FavoriteEntity(AHMED, alpha, now))
        db.courts().addFavorite(FavoriteEntity(AHMED, ids[2], now - 1000))
    }

    companion object {
        const val AHMED = "u_ahmed"
        const val OWNER = "u_owner"
        const val KARIM = "u_karim"
        const val OMAR = "u_omar"
        const val ADMIN = "u_admin"

        /** Test accounts: player@test.com and owner@test.com (the other seeded e-mails use it too). */
        const val TEST_LOGIN_SECRET = "Test@1234"
        const val TEST_PLAYER_EMAIL = "player@test.com"
        const val TEST_OWNER_EMAIL = "owner@test.com"

        /**
         * The repaired version of a pre-v3 seeded account, or null when [current] already has a
         * password. Keeps its old e-mail when the seed e-mail belongs to someone else.
         */
        fun upgradeLegacySeed(current: UserEntity, seed: UserEntity, seedEmailFree: Boolean, hashed: String): UserEntity? =
            if (current.passwordHash != null) {
                null
            } else {
                current.copy(
                    email = if (seedEmailFree) seed.email else current.email,
                    passwordHash = hashed, emailVerified = true, avatarPromptDone = true,
                )
            }

        val USERS = listOf(
            UserEntity(AHMED, "أحمد طارق", TEST_PLAYER_EMAIL, "01012345678", isOwner = false, isAdmin = false, bannedUntil = null, createdAt = 0),
            UserEntity(OWNER, "محمد سامي", TEST_OWNER_EMAIL, "01098765432", isOwner = true, isAdmin = false, bannedUntil = null, createdAt = 0),
            UserEntity(KARIM, "كريم نبيل", "karim@courtpulse.app", "01155566677", isOwner = false, isAdmin = false, bannedUntil = null, createdAt = 0),
            UserEntity(OMAR, "عمر خالد", "omar@courtpulse.app", "01233344455", isOwner = false, isAdmin = false, bannedUntil = null, createdAt = 0),
            UserEntity(ADMIN, "مدير النظام", "admin@courtpulse.app", null, isOwner = false, isAdmin = true, bannedUntil = null, createdAt = 0),
        )

        private fun photos(n: Int, count: Int) = (1..count).joinToString("|") { "court_${n}_$it" }

        private fun court(
            n: Int, count: Int, owner: String?, name: String, nameEn: String, area: Area, address: String, addressEn: String,
            lat: Double, lng: Double, phone: String, surface: Surface, format: Int, price: Int, open: Int, close: Int,
            light: Boolean, shower: Boolean, parking: Boolean, cafe: Boolean, ratingSum: Int, ratingCount: Int,
        ) = CourtEntity(
            ownerId = owner, name = name, nameEn = nameEn, area = area.name, address = address, addressEn = addressEn,
            lat = lat, lng = lng, phone = phone, surface = surface.name, format = format, pricePerHour = price,
            openHour = open, closeHour = close, hasLight = light, hasShower = shower, hasParking = parking, hasCafeteria = cafe,
            photos = photos(n, count), ratingSum = ratingSum, ratingCount = ratingCount, workingHoursText = null,
        )

        val COURTS = listOf(
            court(1, 4, OWNER, "ملعب الأبطال - طنطا", "Champions Arena - Tanta", Area.TANTA, "شارع البحر، طنطا، الغربية", "El Bahr St, Tanta, Gharbia", 30.7865, 31.0004, "01098765432", Surface.ARTIFICIAL, 5, 250, 16, 26, true, true, true, true, 573, 120),
            court(2, 4, null, "ملعب أرينا ألفا", "Arena Alpha", Area.ZAMALEK, "شارع 26 يوليو، الزمالك، القاهرة", "26th of July St, Zamalek, Cairo", 30.0609, 31.2197, "01001112223", Surface.ARTIFICIAL, 5, 250, 14, 26, true, true, false, true, 441, 90),
            court(3, 5, null, "ملعب أبيكس روف توب", "Apex Rooftop", Area.MAADI, "شارع 9، المعادي، القاهرة", "Road 9, Maadi, Cairo", 29.9602, 31.2569, "01002223334", Surface.ARTIFICIAL, 7, 320, 15, 25, true, false, true, true, 307, 64),
            court(4, 3, null, "ملعب مترو دوم", "Metro Dome", Area.NEW_CAIRO, "التسعين الشمالي، التجمع الخامس، القاهرة الجديدة", "North 90th St, Fifth Settlement, New Cairo", 30.0074, 31.4913, "01003334445", Surface.NATURAL, 11, 400, 8, 24, true, true, true, false, 188, 40),
            court(5, 4, null, "ملعب النصر الرياضي", "Al Nasr Sports Field", Area.NASR_CITY, "شارع عباس العقاد، مدينة نصر، القاهرة", "Abbas El Akkad St, Nasr City, Cairo", 30.0566, 31.3301, "01004445556", Surface.ARTIFICIAL, 7, 280, 16, 26, true, true, false, false, 234, 52),
            court(6, 3, null, "ملعب جراند كورت", "Grand Court", Area.OCTOBER, "المحور المركزي، 6 أكتوبر، الجيزة", "Central Axis, 6th of October, Giza", 29.9737, 30.9417, "01005556667", Surface.ARTIFICIAL, 5, 220, 17, 25, true, false, true, false, 132, 30),
            court(7, 5, null, "ملعب الهرم ستار", "Pyramids Star", Area.GIZA, "شارع الهرم، الجيزة", "Al Haram St, Giza", 29.9870, 31.1418, "01006667778", Surface.ARTIFICIAL, 7, 300, 15, 26, true, true, true, true, 207, 45),
            court(8, 4, null, "ملعب سموحة كلوب", "Smouha Club Field", Area.ALEXANDRIA, "شارع فوزي معاذ، سموحة، الإسكندرية", "Fawzy Moaz St, Smouha, Alexandria", 31.2156, 29.9553, "01007778889", Surface.NATURAL, 11, 450, 9, 23, true, true, true, true, 179, 38),
            court(9, 3, null, "ملعب ستانلي باي", "Stanley Bay Pitch", Area.ALEXANDRIA, "طريق الكورنيش، ستانلي، الإسكندرية", "Corniche Rd, Stanley, Alexandria", 31.2336, 29.9500, "01008889990", Surface.ARTIFICIAL, 5, 200, 16, 24, true, false, false, true, 95, 22),
            court(10, 4, null, "ملعب زايد بارك", "Zayed Park Field", Area.OCTOBER, "الحي الثاني عشر، الشيخ زايد، الجيزة", "12th District, Sheikh Zayed, Giza", 30.0444, 30.9800, "01009990001", Surface.NATURAL, 7, 350, 15, 26, true, true, true, false, 336, 70),
        )
    }
}

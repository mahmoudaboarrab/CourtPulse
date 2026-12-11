package com.courtpulse.app.core

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.TimeZone
import java.time.ZoneId

class TimeUtilsTest {

    private lateinit var originalZone: TimeZone
    private val monday = LocalDate.of(2026, 12, 7)
    private val mondayMidnightUtc = monday.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    @Before
    fun setUp() {
        originalZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    }

    @After
    fun tearDown() {
        TimeZone.setDefault(originalZone)
    }

    // ── Slot labels ──

    @Test
    fun hourLabel_padsSingleDigitHours() {
        assertEquals("00:00", TimeUtils.hourLabel(0))
        assertEquals("09:00", TimeUtils.hourLabel(9))
        assertEquals("23:00", TimeUtils.hourLabel(23))
    }

    @Test
    fun hourLabel_wrapsSlotsAfterMidnight() {
        assertEquals("00:00", TimeUtils.hourLabel(24))
        assertEquals("01:00", TimeUtils.hourLabel(25))
    }

    @Test
    fun slotRange_formatsOneHourRange() {
        assertEquals("21:00 – 22:00", TimeUtils.slotRange(21))
        assertEquals("23:00 – 00:00", TimeUtils.slotRange(23))
        assertEquals("00:00 – 01:00", TimeUtils.slotRange(24))
    }

    // ── Slot times ──

    @Test
    fun slotStart_isMidnightPlusSlotHours() {
        assertEquals(mondayMidnightUtc, TimeUtils.slotStart(monday, 0))
        assertEquals(mondayMidnightUtc + 21 * TimeUtils.HOUR_MS, TimeUtils.slotStart(monday, 21))
    }

    @Test
    fun slotStart_afterMidnightSlotEqualsNextDayEarlySlot() {
        assertEquals(TimeUtils.slotStart(monday.plusDays(1), 1), TimeUtils.slotStart(monday, 25))
    }

    @Test
    fun today_returnsCalendarDateOfEpoch() {
        assertEquals(monday, TimeUtils.today(TimeUtils.slotStart(monday, 23)))
        assertEquals(monday.plusDays(1), TimeUtils.today(TimeUtils.slotStart(monday, 24)))
    }

    @Test
    fun clockLabel_formatsHoursAndMinutes() {
        val epoch = TimeUtils.slotStart(monday, 21) + 30 * TimeUtils.MINUTE_MS
        assertEquals("21:30", TimeUtils.clockLabel(epoch))
    }

    @Test
    fun slotStart_keepsWallClockHourOnDstDay() {
        val cairo = ZoneId.of("Africa/Cairo")
        TimeZone.setDefault(TimeZone.getTimeZone(cairo))
        // Egypt springs forward at 00:00 on Fri 24 Apr 2026 (that midnight does not exist).
        val dstDay = LocalDate.of(2026, 4, 24)
        assertEquals(dstDay.atTime(21, 0).atZone(cairo).toInstant().toEpochMilli(), TimeUtils.slotStart(dstDay, 21))
        assertEquals("21:00", TimeUtils.clockLabel(TimeUtils.slotStart(dstDay, 21)))
    }

    // ── Date labels ──

    @Test
    fun dd_padsDayOfMonth() {
        assertEquals("07", TimeUtils.dd(monday))
        assertEquals("25", TimeUtils.dd(LocalDate.of(2026, 12, 25)))
    }

    @Test
    fun englishLabels() {
        val en = AppLanguage.EN
        assertEquals("Monday", TimeUtils.dayName(monday, en))
        assertEquals("Mon", TimeUtils.shortDayName(monday, en))
        assertEquals("December", TimeUtils.monthName(monday, en))
        assertEquals("07 December", TimeUtils.dayMonth(monday, en))
        assertEquals("Monday 07 December", TimeUtils.fullDay(monday, en))
        assertEquals("07 December 2026", TimeUtils.dayMonthYear(monday, en))
        assertEquals("07 December • 21:00", TimeUtils.dateTime(TimeUtils.slotStart(monday, 21), en))
    }

    @Test
    fun arabicLabels_useFullDayNameAndArabicMonth() {
        val ar = AppLanguage.AR
        assertEquals(TimeUtils.dayName(monday, ar), TimeUtils.shortDayName(monday, ar))
        val month = TimeUtils.monthName(monday, ar)
        assertTrue(month.isNotBlank())
        assertFalse("Arabic month should not contain Latin letters: $month", month.any { it in 'A'..'z' })
        val full = TimeUtils.dayMonthYear(monday, ar)
        assertTrue(full.startsWith("07 "))
        assertTrue(full.endsWith(" 2026"))
    }

    // ── Business rules ──

    @Test
    fun businessRuleConstants() {
        assertEquals(4 * 3_600_000L, TimeUtils.FREE_CANCEL_WINDOW_MS)
        assertEquals(10 * 60_000L, TimeUtils.NO_SHOW_AFTER_MS)
        assertEquals(3_600_000L, TimeUtils.REMINDER_BEFORE_MS)
        assertEquals(30 * 86_400_000L, TimeUtils.BAN_DURATION_MS)
        assertEquals(3, TimeUtils.MAX_STRIKES)
        assertEquals(14, TimeUtils.BOOKING_DAYS_AHEAD)
    }
}

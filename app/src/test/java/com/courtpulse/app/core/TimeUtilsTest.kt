package com.courtpulse.app.core

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.util.TimeZone

class TimeUtilsTest {

    private lateinit var originalZone: TimeZone
    private val monday = LocalDate.of(2026, 12, 7)

    @Before
    fun setUp() {
        originalZone = TimeZone.getDefault()
        // The phone is in another zone on purpose: the app must still follow Cairo time.
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    }

    @After
    fun tearDown() {
        TimeZone.setDefault(originalZone)
    }

    private fun cairo(date: LocalDate, hour: Int, minute: Int = 0): Long =
        date.atTime(hour, minute).atZone(ZoneId.of("Africa/Cairo")).toInstant().toEpochMilli()

    // ── Zone ──

    @Test
    fun zone_isCairo() {
        assertEquals(ZoneId.of("Africa/Cairo"), TimeUtils.zone)
    }

    @Test
    fun today_followsCairoMidnight() {
        assertEquals(monday, TimeUtils.today(cairo(monday, 0)))
        assertEquals(monday, TimeUtils.today(cairo(monday, 23, 59)))
        assertEquals(monday.plusDays(1), TimeUtils.today(cairo(monday, 23) + TimeUtils.HOUR_MS))
    }

    @Test
    fun clockLabel_showsCairoWallClock() {
        assertEquals("21:30", TimeUtils.clockLabel(cairo(monday, 21, 30)))
        assertEquals("00:00", TimeUtils.clockLabel(cairo(monday, 0)))
    }

    @Test
    fun clockLabel_keepsWallClockInSummerTime() {
        assertEquals("21:00", TimeUtils.clockLabel(cairo(LocalDate.of(2026, 7, 1), 21)))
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
        assertEquals("07 December • 21:00", TimeUtils.dateTime(cairo(monday, 21), en))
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

    // ── Constants ──

    @Test
    fun timeConstants() {
        assertEquals(60_000L, TimeUtils.MINUTE_MS)
        assertEquals(3_600_000L, TimeUtils.HOUR_MS)
        assertEquals(86_400_000L, TimeUtils.DAY_MS)
        assertEquals(TimeUtils.HOUR_MS, TimeUtils.REMINDER_BEFORE_MS)
        assertEquals(14, TimeUtils.BOOKING_DAYS_AHEAD)
    }
}

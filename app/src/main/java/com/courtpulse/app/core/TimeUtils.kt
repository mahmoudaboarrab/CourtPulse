package com.courtpulse.app.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

object TimeUtils {
    /**
     * The backend runs on Africa/Cairo (config/app.php) and sends booking dates and times as Cairo wall-clock
     * values, so every conversion uses that zone, whatever the phone's own zone is.
     */
    val zone: ZoneId = ZoneId.of("Africa/Cairo")

    const val HOUR_MS = 3_600_000L
    const val MINUTE_MS = 60_000L
    const val DAY_MS = 24 * HOUR_MS
    const val REMINDER_BEFORE_MS = HOUR_MS

    /** How many days ahead the booking date strip shows (today + 13). */
    const val BOOKING_DAYS_AHEAD = 14

    fun today(now: Long): LocalDate = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()

    fun clockLabel(epoch: Long): String =
        DateTimeFormatter.ofPattern("HH:mm").format(Instant.ofEpochMilli(epoch).atZone(zone))

    fun dayName(date: LocalDate, lang: AppLanguage): String =
        date.dayOfWeek.getDisplayName(TextStyle.FULL, lang.locale)

    fun shortDayName(date: LocalDate, lang: AppLanguage): String =
        date.dayOfWeek.getDisplayName(if (lang == AppLanguage.AR) TextStyle.FULL else TextStyle.SHORT, lang.locale)

    fun monthName(date: LocalDate, lang: AppLanguage): String =
        date.month.getDisplayName(TextStyle.FULL, lang.locale)

    fun dd(date: LocalDate): String = date.dayOfMonth.toString().padStart(2, '0')

    /** "07 ديسمبر" / "07 December" */
    fun dayMonth(date: LocalDate, lang: AppLanguage) = dd(date) + " " + monthName(date, lang)

    /** "الإثنين 07 ديسمبر" / "Monday 07 December" */
    fun fullDay(date: LocalDate, lang: AppLanguage) = dayName(date, lang) + " " + dayMonth(date, lang)

    /** "07 ديسمبر 2026" */
    fun dayMonthYear(date: LocalDate, lang: AppLanguage) = dayMonth(date, lang) + " " + date.year

    fun dateTime(epoch: Long, lang: AppLanguage): String {
        val d = Instant.ofEpochMilli(epoch).atZone(zone)
        return dayMonth(d.toLocalDate(), lang) + " • " + clockLabel(epoch)
    }
}

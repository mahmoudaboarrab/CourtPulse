package com.courtpulse.app.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

object TimeUtils {
    val zone: ZoneId get() = ZoneId.systemDefault()
    const val HOUR_MS = 3_600_000L
    const val MINUTE_MS = 60_000L
    const val DAY_MS = 24 * HOUR_MS
    const val FREE_CANCEL_WINDOW_MS = 4 * HOUR_MS
    const val NO_SHOW_AFTER_MS = 10 * MINUTE_MS
    const val REMINDER_BEFORE_MS = HOUR_MS
    const val BAN_DURATION_MS = 30 * DAY_MS
    const val MAX_STRIKES = 3
    const val BOOKING_DAYS_AHEAD = 14

    fun today(now: Long): LocalDate = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()

    /** Moment the owner may report a no-show: [NO_SHOW_AFTER_MS] (10 min) after the slot starts. */
    fun noShowReportOpensAt(startAt: Long): Long = startAt + NO_SHOW_AFTER_MS

    /** Single source of the no-show timing rule (enforced by the repository, mirrored by the UI button). */
    fun canReportNoShowAt(startAt: Long, now: Long): Boolean = now >= noShowReportOpensAt(startAt)

    /**
     * Slot id = hour of the operating day; 24/25 are after midnight.
     * Computed on the wall clock (date + N hours, then zoned) so DST days (Egypt switches at 00:00)
     * still give 21:00 for slot 21 instead of being shifted by an hour.
     */
    fun slotStart(date: LocalDate, slotId: Int): Long =
        date.atStartOfDay().plusHours(slotId.toLong()).atZone(zone).toInstant().toEpochMilli()

    fun hourLabel(slotId: Int): String = (slotId % 24).toString().padStart(2, '0') + ":00"

    /** "21:00 – 22:00" */
    fun slotRange(slotId: Int): String = hourLabel(slotId) + " – " + hourLabel(slotId + 1)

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

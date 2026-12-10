package com.courtpulse.app.util

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

/**
 * أدوات التاريخ والوقت المعتمدة في المشروع.
 * صيغة التاريخ: yyyy-MM-dd
 * صيغة الوقت: HH:mm
 * صيغة Slot ID: {fieldId}_{date}_{startTime}
 */
object DateTimeUtils {

    const val DATE_PATTERN = "yyyy-MM-dd"
    const val TIME_PATTERN = "HH:mm"

    /** تدعم ساعات العمل حتى "24:00" وفق المواصفات. */
    const val END_OF_DAY_TIME = "24:00"

    // إصلاح: ResolverStyle.STRICT + "uuuu" — الـ SMART الافتراضي كان بيقبل "2026-02-30" ويحوّله بصمت لـ 02-28،
    // فكان بيتخزن Slot بتاريخ نصي مش موجود أصلًا.
    private val dateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT)
    private val timeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern(TIME_PATTERN).withResolverStyle(ResolverStyle.STRICT)

    fun formatDate(date: LocalDate): String = date.format(dateFormatter)

    fun formatTime(time: LocalTime): String = time.format(timeFormatter)

    fun parseDate(value: String): LocalDate = LocalDate.parse(value.trim(), dateFormatter)

    /**
     * يحوّل نص الوقت إلى LocalTime، مع دعم خاص للقيمة "24:00"
     * (غير مدعومة افتراضيًا في LocalTime لأن أقصى قيمة هي 23:59).
     */
    fun parseTimeOrEndOfDay(value: String): LocalTime {
        val trimmed = value.trim()
        if (trimmed == END_OF_DAY_TIME) return LocalTime.MAX
        return LocalTime.parse(trimmed, timeFormatter)
    }

    /** true لو النص تاريخ صحيح بصيغة yyyy-MM-dd. */
    fun isValidDate(value: String): Boolean {
        val trimmed = value.trim()
        return trimmed.length == DATE_PATTERN.length && runCatching { parseDate(trimmed) }.isSuccess
    }

    /** true لو النص وقت صحيح بصيغة HH:mm (أو "24:00" لو [allowEndOfDay]). */
    fun isValidTime(value: String, allowEndOfDay: Boolean = true): Boolean {
        val trimmed = value.trim()
        if (trimmed == END_OF_DAY_TIME) return allowEndOfDay
        return trimmed.length == TIME_PATTERN.length &&
            runCatching { LocalTime.parse(trimmed, timeFormatter) }.isSuccess
    }

    /** عدد الدقائق من بداية اليوم ("24:00" = 1440) — للمقارنة بين الأوقات بأمان. */
    fun minutesOfDay(value: String): Int {
        val trimmed = value.trim()
        if (trimmed == END_OF_DAY_TIME) return 24 * 60
        val time = LocalTime.parse(trimmed, timeFormatter)
        return time.hour * 60 + time.minute
    }

    fun buildSlotId(fieldId: String, date: String, startTime: String): String =
        "${fieldId}_${date}_${startTime}"

    /** اللحظة الفعلية لبداية/نهاية موعد ("24:00" = منتصف ليل اليوم التالي). */
    fun toDateTime(date: String, time: String): LocalDateTime {
        val day = parseDate(date)
        return if (time.trim() == END_OF_DAY_TIME) {
            LocalDateTime.of(day.plusDays(1), LocalTime.MIDNIGHT)
        } else {
            LocalDateTime.of(day, parseTimeOrEndOfDay(time))
        }
    }

    /** كل الحسابات الزمنية ("عدّى ولا لأ") بتوقيت القاهرة، زي ما متفق مع الـ API. */
    val CAIRO: ZoneId = ZoneId.of("Africa/Cairo")

    fun nowCairo(): LocalDateTime = LocalDateTime.now(CAIRO)

    fun todayCairo(): LocalDate = LocalDate.now(CAIRO)

    fun isInPast(date: String, startTime: String): Boolean =
        toDateTime(date, startTime).isBefore(nowCairo())

    /** مدة الموعد بالساعات (مثلاً 18:00 → 19:30 = 1.5). */
    fun hoursBetween(startTime: String, endTime: String): Double =
        (minutesOfDay(endTime) - minutesOfDay(startTime)) / 60.0
}

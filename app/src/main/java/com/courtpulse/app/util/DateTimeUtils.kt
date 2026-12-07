package com.courtpulse.app.util

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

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

    private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern(DATE_PATTERN)
    private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern(TIME_PATTERN)

    fun formatDate(date: LocalDate): String = date.format(dateFormatter)

    fun formatTime(time: LocalTime): String = time.format(timeFormatter)

    fun parseDate(value: String): LocalDate = LocalDate.parse(value, dateFormatter)

    /**
     * يحوّل نص الوقت إلى LocalTime، مع دعم خاص للقيمة "24:00"
     * (غير مدعومة افتراضيًا في LocalTime لأن أقصى قيمة هي 23:59).
     */
    fun parseTimeOrEndOfDay(value: String): LocalTime {
        if (value == END_OF_DAY_TIME) return LocalTime.MAX
        return LocalTime.parse(value, timeFormatter)
    }

    fun buildSlotId(fieldId: String, date: String, startTime: String): String =
        "${fieldId}_${date}_${startTime}"

    fun isInPast(date: String, startTime: String): Boolean {
        val slotDate = parseDate(date)
        val slotTime = parseTimeOrEndOfDay(startTime)
        val slotDateTime = if (slotTime == LocalTime.MAX) {
            LocalDateTime.of(slotDate, LocalTime.MAX)
        } else {
            LocalDateTime.of(slotDate, slotTime)
        }
        return slotDateTime.isBefore(LocalDateTime.now())
    }
}

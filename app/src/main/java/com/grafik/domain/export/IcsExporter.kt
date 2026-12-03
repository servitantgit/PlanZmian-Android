package com.grafik.domain.export

import com.grafik.domain.Brigade
import com.grafik.domain.PersonalData
import com.grafik.domain.ScheduleEngine
import com.grafik.domain.ShiftType
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Builds an RFC 5545 calendar using the same floating local times as the web export. */
object IcsExporter {

    fun build(data: PersonalData, year: Int, brigade: Brigade): String {
        val lines = mutableListOf(
            "BEGIN:VCALENDAR",
            "VERSION:2.0",
            "PRODID:-//Plan Zmian//PL",
        )

        for (month in 1..12) {
            for (day in 1..ScheduleEngine.daysInMonth(year, month)) {
                val date = LocalDate.of(year, month, day)
                val shift = ScheduleEngine.scheduledShift(data, year, month, day, brigade)
                if (ScheduleEngine.isVacation(data, year, month, day, brigade) || !shift.isWorking) continue

                val (startHour, endHour) = when (shift) {
                    ShiftType.MORNING -> 6 to 14
                    ShiftType.AFTERNOON -> 14 to 22
                    ShiftType.NIGHT -> 22 to 30
                    else -> continue
                }
                val start = date.atTime(startHour, 0)
                val end = date.atStartOfDay().plusHours(endHour.toLong())
                lines += event(
                    uid = "$year-$month-$day-${brigade.id}@planzmian",
                    start = formatDateTime(start),
                    end = formatDateTime(end),
                    summary = "${shift.code} - Brygada ${brigade.id}",
                )
            }
        }

        data.vacations[brigade.id].orEmpty().forEach { key ->
            val date = parseDate(key) ?: return@forEach
            if (date.year != year) return@forEach
            lines += event(
                uid = "urlop-$year-${date.monthValue}-${date.dayOfMonth}-${brigade.id}@planzmian",
                start = date.format(DATE_FORMAT),
                end = date.plusDays(1).format(DATE_FORMAT),
                summary = "🌴 URLOP - Brygada ${brigade.id}",
                dateOnly = true,
            )
        }

        lines += "END:VCALENDAR"
        return lines.joinToString("\r\n", postfix = "\r\n")
    }

    private fun event(
        uid: String,
        start: String,
        end: String,
        summary: String,
        dateOnly: Boolean = false,
    ): List<String> = listOf(
        "BEGIN:VEVENT",
        "UID:$uid",
        if (dateOnly) "DTSTART;VALUE=DATE:$start" else "DTSTART:$start",
        if (dateOnly) "DTEND;VALUE=DATE:$end" else "DTEND:$end",
        "SUMMARY:${escapeText(summary)}",
        "END:VEVENT",
    )

    private fun parseDate(key: String): LocalDate? {
        val parts = key.split('-')
        if (parts.size != 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        return runCatching { LocalDate.of(year, month, day) }.getOrNull()
    }

    private fun formatDateTime(value: LocalDateTime): String = value.format(DATE_TIME_FORMAT)

    private fun escapeText(value: String): String = value
        .replace("\\", "\\\\")
        .replace(";", "\\;")
        .replace(",", "\\,")
        .replace("\n", "\\n")

    private val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.BASIC_ISO_DATE
    private val DATE_TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")
}

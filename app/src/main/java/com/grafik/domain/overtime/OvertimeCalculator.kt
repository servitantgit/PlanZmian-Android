package com.grafik.domain.overtime

import com.grafik.domain.OvertimeEntry
import com.grafik.domain.ShiftType
import java.time.LocalDate
import kotlin.math.roundToInt

enum class OvertimePosition { BEFORE, AFTER, WEEKEND }

data class OvertimeBreakdown(
    val h50: Double = 0.0,
    val h100: Double = 0.0,
    val h200: Double = 0.0,
) {
    val totalHours: Double get() = h50 + h100 + h200
    val paidHours: Double get() = h50 * 1.5 + h100 * 2.0 + h200 * 3.0
    val highestRate: Int get() = when {
        h200 > 0.0 -> 200
        h100 > 0.0 -> 100
        h50 > 0.0 -> 50
        else -> 0
    }

    operator fun plus(other: OvertimeBreakdown) = OvertimeBreakdown(
        h50 = h50 + other.h50,
        h100 = h100 + other.h100,
        h200 = h200 + other.h200,
    )
}

data class OvertimeTimeRange(val fromMinute: Int, val toMinute: Int)

/**
 * Pure overtime rules matching PlanZmian web behavior:
 * holiday = +200%; weekend-hours entry = +100%; ordinary before/after
 * hours are classified minute-by-minute (22:00–06:00 = +100%, otherwise +50%).
 */
object OvertimeCalculator {

    fun isValidBeforeAfterHours(hours: Double?): Boolean =
        hours == null || (hours.isFinite() && hours > 0.0 && hours <= 5.0)

    fun isValidWeekendHours(hours: Double?): Boolean =
        hours == null || (hours.isFinite() && hours >= 0.5 && hours <= 24.0)

    fun categorize(
        date: LocalDate,
        shift: ShiftType?,
        position: OvertimePosition,
        hours: Double,
        isHoliday: Boolean,
    ): OvertimeBreakdown {
        if (!hours.isFinite() || hours <= 0.0) return OvertimeBreakdown()
        if (isHoliday) return OvertimeBreakdown(h200 = hours)

        if (position == OvertimePosition.WEEKEND) {
            return OvertimeBreakdown(h100 = hours)
        }

        val shiftTimes = shiftTimes(shift)
            ?: return OvertimeBreakdown()
        val durationMinutes = (hours * 60.0).roundToInt().coerceAtLeast(0)
        val startMinute = when (position) {
            OvertimePosition.BEFORE -> shiftTimes.first - durationMinutes
            OvertimePosition.AFTER -> shiftTimes.second
            OvertimePosition.WEEKEND -> error("Handled above")
        }

        var nightMinutes = 0
        var dayMinutes = 0
        repeat(durationMinutes) { offset ->
            val minuteOfDay = Math.floorMod(startMinute + offset, MINUTES_PER_DAY)
            val hour = minuteOfDay / 60
            if (hour >= 22 || hour < 6) nightMinutes++ else dayMinutes++
        }

        return OvertimeBreakdown(
            h50 = dayMinutes / 60.0,
            h100 = nightMinutes / 60.0,
        )
    }

    fun timeRange(
        shift: ShiftType,
        position: OvertimePosition,
        hours: Double,
    ): OvertimeTimeRange? {
        if (!hours.isFinite() || hours < 0.0) return null
        val times = shiftTimes(shift) ?: return null
        val duration = (hours * 60.0).roundToInt()
        val from: Int
        val to: Int
        when (position) {
            OvertimePosition.BEFORE -> {
                from = Math.floorMod(times.first - duration, MINUTES_PER_DAY)
                to = Math.floorMod(times.first, MINUTES_PER_DAY)
            }
            OvertimePosition.AFTER -> {
                from = Math.floorMod(times.second, MINUTES_PER_DAY)
                to = Math.floorMod(times.second + duration, MINUTES_PER_DAY)
            }
            OvertimePosition.WEEKEND -> return null
        }
        return OvertimeTimeRange(from, to)
    }

    fun forDay(
        date: LocalDate,
        factoryShift: ShiftType,
        scheduledShift: ShiftType,
        isVacation: Boolean,
        entry: OvertimeEntry?,
        isHoliday: Boolean,
    ): OvertimeBreakdown {
        val result = OvertimeBreakdown()
        var total = result

        if (scheduledShift.isWorking) {
            total += categorize(date, scheduledShift, OvertimePosition.BEFORE, entry?.beforeHours ?: 0.0, isHoliday)
            total += categorize(date, scheduledShift, OvertimePosition.AFTER, entry?.afterHours ?: 0.0, isHoliday)
        }

        val weekendHours = entry?.weekendHours ?: 0.0
        if (!isVacation && weekendHours > 0.0) {
            total += categorize(date, null, OvertimePosition.WEEKEND, weekendHours, isHoliday)
        }

        // A personal shift added on a factory-free day counts as an extra
        // eight-hour shift only on Sunday or a public holiday. Weekend-hours
        // entries and vacation are mutually exclusive with this automatic rule.
        if (
            !isVacation &&
            factoryShift == ShiftType.FREE &&
            scheduledShift.isWorking &&
            weekendHours <= 0.0
        ) {
            when {
                isHoliday -> total += OvertimeBreakdown(h200 = 8.0)
                date.dayOfWeek.value == 7 -> total += OvertimeBreakdown(h100 = 8.0)
            }
        }

        return total
    }

    fun totalHours(entry: OvertimeEntry?): Double = if (entry == null) 0.0 else
        (entry.beforeHours ?: 0.0) + (entry.afterHours ?: 0.0) + (entry.weekendHours ?: 0.0)

    private fun shiftTimes(shift: ShiftType?): Pair<Int, Int>? = when (shift) {
        ShiftType.MORNING -> 6 * 60 to 14 * 60
        ShiftType.AFTERNOON -> 14 * 60 to 22 * 60
        ShiftType.NIGHT -> 22 * 60 to 30 * 60
        else -> null
    }

    private const val MINUTES_PER_DAY = 24 * 60
}

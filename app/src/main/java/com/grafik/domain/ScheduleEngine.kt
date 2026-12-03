package com.grafik.domain

import com.grafik.data.FactoryScheduleCatalog
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * Resolves factory + personal shifts for a given day (mirrors core.js getShiftAt logic).
 */
object ScheduleEngine {

    fun isScheduleAvailable(year: Int): Boolean = FactoryScheduleCatalog.year(year) != null

    fun factoryShift(year: Int, month: Int, day: Int, brigade: Brigade): ShiftType {
        val code = FactoryScheduleCatalog.shiftAt(year, month, day, brigade) ?: return ShiftType.UNKNOWN
        return ShiftType.fromCode(code)
    }

    fun isVacation(data: PersonalData, year: Int, month: Int, day: Int, brigade: Brigade): Boolean {
        val key = dayKey(year, month, day)
        return data.vacations[brigade.id]?.contains(key) == true
    }

    fun effectiveShift(
        data: PersonalData,
        year: Int,
        month: Int,
        day: Int,
        brigade: Brigade,
    ): ShiftType {
        if (isVacation(data, year, month, day, brigade)) return ShiftType.VACATION
        val customKey = "${dayKey(year, month, day)}-${brigade.id}"
        val custom = data.customShifts[customKey]
        if (custom != null) return ShiftType.fromCode(custom)
        return factoryShift(year, month, day, brigade)
    }

    fun dayInfo(
        data: PersonalData,
        year: Int,
        month: Int,
        day: Int,
        brigade: Brigade,
    ): DayInfo {
        val factory = factoryShift(year, month, day, brigade)
        val vac = isVacation(data, year, month, day, brigade)
        val effective = effectiveShift(data, year, month, day, brigade)
        val note = data.notes[dayKey(year, month, day)]
        val ot = data.overtimes[otKey(year, month, day, brigade.id)]
        val holiday = Holidays.get(year, month, day, data.country)
        return DayInfo(year, month, day, brigade, factory, effective, vac, note, ot, holiday)
    }

    /** True if [year]-[month]-[day] is a public holiday for the configured country. */
    fun isHoliday(data: PersonalData, year: Int, month: Int, day: Int): Boolean =
        Holidays.isHoliday(year, month, day, data.country)

    fun daysInMonth(year: Int, month: Int): Int = YearMonth.of(year, month).lengthOfMonth()

    fun plannedHours(year: Int, month: Int, brigade: Brigade): Int =
        FactoryScheduleCatalog.plannedHours(year, month, brigade) ?: 0

    /** Calendar days marked as vacation in [year]. */
    fun vacationDaysUsed(data: PersonalData, year: Int, brigade: Brigade): Int {
        val list = data.vacations[brigade.id] ?: return 0
        return list.count { it.startsWith("$year-") }
    }

    /**
     * Working-day equivalent of vacation: counts only days that would have been
     * a factory working shift (R/P/N), not free days. Closer to HR vacation quota.
     */
    fun vacationWorkingDaysUsed(data: PersonalData, year: Int, brigade: Brigade): Int {
        val list = data.vacations[brigade.id] ?: return 0
        var n = 0
        for (key in list) {
            if (!key.startsWith("$year-")) continue
            val parts = key.split("-")
            if (parts.size < 3) continue
            val m = parts[1].toIntOrNull() ?: continue
            val d = parts[2].toIntOrNull() ?: continue
            val factory = factoryShift(year, m, d, brigade)
            if (factory.isWorking) n++
        }
        return n
    }

    fun vacationLimit(data: PersonalData, brigade: Brigade): Int =
        data.vacationLimits[brigade.id] ?: 26

    fun vacationRemaining(data: PersonalData, year: Int, brigade: Brigade): Int {
        val limit = vacationLimit(data, brigade)
        return (limit - vacationWorkingDaysUsed(data, year, brigade)).coerceAtLeast(0)
    }

    /** True if adding one more vacation day would exceed limit (working-day basis). */
    fun wouldExceedVacationLimit(
        data: PersonalData,
        year: Int,
        month: Int,
        day: Int,
        brigade: Brigade,
    ): Boolean {
        if (isVacation(data, year, month, day, brigade)) return false // removing
        val factory = factoryShift(year, month, day, brigade)
        if (!factory.isWorking) return false // free day doesn't count toward quota
        return vacationRemaining(data, year, brigade) <= 0
    }

    fun nextShiftDay(
        data: PersonalData,
        brigade: Brigade,
        from: LocalDate = LocalDate.now(),
        maxLookahead: Int = 60,
    ): LocalDate? {
        var d = from
        repeat(maxLookahead) {
            val info = dayInfo(data, d.year, d.monthValue, d.dayOfMonth, brigade)
            if (info.effectiveShift.isWorking) return d
            d = d.plusDays(1)
        }
        return null
    }

    fun daysUntilFree(data: PersonalData, brigade: Brigade, from: LocalDate = LocalDate.now()): Int? {
        var d = from
        var count = 0
        repeat(40) {
            val info = dayInfo(data, d.year, d.monthValue, d.dayOfMonth, brigade)
            if (info.effectiveShift == ShiftType.UNKNOWN) return null
            if (!info.effectiveShift.isWorking) return count
            count++
            d = d.plusDays(1)
        }
        return count
    }

    fun todayInfo(data: PersonalData, brigade: Brigade, today: LocalDate = LocalDate.now()): DayInfo =
        dayInfo(data, today.year, today.monthValue, today.dayOfMonth, brigade)

    fun monthOvertimeTotal(data: PersonalData, year: Int, month: Int, brigade: Brigade): Double {
        var total = 0.0
        val days = daysInMonth(year, month)
        for (d in 1..days) {
            val key = otKey(year, month, d, brigade.id)
            data.overtimes[key]?.let {
                total += OvertimeLogic.totalHours(it)
            }
        }
        return total
    }

    fun yearOvertimeTotal(data: PersonalData, year: Int, brigade: Brigade): Double {
        var total = 0.0
        for (m in 1..12) {
            total += monthOvertimeTotal(data, year, m, brigade)
        }
        return total
    }

    fun yearPlannedHours(year: Int, brigade: Brigade): Int {
        var total = 0
        for (m in 1..12) {
            total += plannedHours(year, m, brigade)
        }
        return total
    }

    fun isSunday(year: Int, month: Int, day: Int): Boolean =
        LocalDate.of(year, month, day).dayOfWeek == DayOfWeek.SUNDAY
}

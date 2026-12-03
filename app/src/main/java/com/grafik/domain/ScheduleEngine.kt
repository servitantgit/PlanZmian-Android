package com.grafik.domain

import com.grafik.data.FactoryScheduleCatalog
import com.grafik.domain.overtime.OvertimeBreakdown
import com.grafik.domain.overtime.OvertimeCalculator
import com.grafik.domain.schedule.ShiftResolver
import com.grafik.domain.vacation.VacationCalculator
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * Facade for domain calculations. Detailed shift, vacation and overtime rules
 * live in independent pure modules so they can be tested without Compose.
 */
object ScheduleEngine {

    fun isScheduleAvailable(year: Int): Boolean = FactoryScheduleCatalog.year(year) != null

    fun factoryShift(year: Int, month: Int, day: Int, brigade: Brigade): ShiftType {
        val code = FactoryScheduleCatalog.shiftAt(year, month, day, brigade) ?: return ShiftType.UNKNOWN
        return ShiftResolver.fromCode(code)
    }

    fun isVacation(data: PersonalData, year: Int, month: Int, day: Int, brigade: Brigade): Boolean =
        data.vacations[brigade.id]?.contains(dayKey(year, month, day)) == true

    /** The shift underneath a vacation marker, including a personal override. */
    fun scheduledShift(
        data: PersonalData,
        year: Int,
        month: Int,
        day: Int,
        brigade: Brigade,
    ): ShiftType {
        val key = dayKey(year, month, day) + "-" + brigade.id
        return ShiftResolver.withoutVacation(
            factory = factoryShift(year, month, day, brigade),
            personalOverride = data.customShifts[key],
        )
    }

    fun effectiveShift(
        data: PersonalData,
        year: Int,
        month: Int,
        day: Int,
        brigade: Brigade,
    ): ShiftType = ShiftResolver.effective(
        factory = factoryShift(year, month, day, brigade),
        personalOverride = data.customShifts[dayKey(year, month, day) + "-" + brigade.id],
        isVacation = isVacation(data, year, month, day, brigade),
    )

    fun dayInfo(
        data: PersonalData,
        year: Int,
        month: Int,
        day: Int,
        brigade: Brigade,
    ): DayInfo {
        val factory = factoryShift(year, month, day, brigade)
        val vacation = isVacation(data, year, month, day, brigade)
        val effective = effectiveShift(data, year, month, day, brigade)
        val note = data.notes[dayKey(year, month, day)]
        val overtime = data.overtimes[otKey(year, month, day, brigade.id)]
        val holiday = Holidays.get(year, month, day, data.country)
        return DayInfo(year, month, day, brigade, factory, effective, vacation, note, overtime, holiday)
    }

    fun isHoliday(data: PersonalData, year: Int, month: Int, day: Int): Boolean =
        Holidays.isHoliday(year, month, day, data.country)

    fun daysInMonth(year: Int, month: Int): Int = YearMonth.of(year, month).lengthOfMonth()

    fun plannedHours(year: Int, month: Int, brigade: Brigade): Int =
        FactoryScheduleCatalog.plannedHours(year, month, brigade) ?: 0

    /** Calendar vacation days on effective working shifts, excluding pre-tracking use. */
    fun vacationWorkingDaysUsed(data: PersonalData, year: Int, brigade: Brigade): Int =
        VacationCalculator.calendarWorkingDaysUsed(data, year, brigade) { date ->
            scheduledShift(data, date.year, date.monthValue, date.dayOfMonth, brigade)
        }

    fun vacationPreUsed(data: PersonalData, brigade: Brigade): Int =
        VacationCalculator.preUsed(data, brigade)

    fun vacationTotalUsed(data: PersonalData, year: Int, brigade: Brigade): Int =
        VacationCalculator.totalUsed(data, year, brigade) { date ->
            scheduledShift(data, date.year, date.monthValue, date.dayOfMonth, brigade)
        }

    fun vacationLimit(data: PersonalData, brigade: Brigade): Int =
        VacationCalculator.limit(data, brigade)

    fun vacationRemaining(data: PersonalData, year: Int, brigade: Brigade): Int =
        VacationCalculator.remaining(data, year, brigade) { date ->
            scheduledShift(data, date.year, date.monthValue, date.dayOfMonth, brigade)
        }

    fun wouldExceedVacationLimit(
        data: PersonalData,
        year: Int,
        month: Int,
        day: Int,
        brigade: Brigade,
    ): Boolean = VacationCalculator.wouldExceedLimit(
        data,
        LocalDate.of(year, month, day),
        brigade,
    ) { date ->
        scheduledShift(data, date.year, date.monthValue, date.dayOfMonth, brigade)
    }

    fun nextShiftDay(
        data: PersonalData,
        brigade: Brigade,
        from: LocalDate = LocalDate.now(),
        maxLookahead: Int = 60,
    ): LocalDate? {
        var date = from
        repeat(maxLookahead) {
            if (effectiveShift(data, date.year, date.monthValue, date.dayOfMonth, brigade).isWorking) {
                return date
            }
            date = date.plusDays(1)
        }
        return null
    }

    fun daysUntilFree(data: PersonalData, brigade: Brigade, from: LocalDate = LocalDate.now()): Int? {
        var date = from
        var count = 0
        repeat(40) {
            val shift = effectiveShift(data, date.year, date.monthValue, date.dayOfMonth, brigade)
            if (shift == ShiftType.UNKNOWN) return null
            if (!shift.isWorking) return count
            count++
            date = date.plusDays(1)
        }
        return count
    }

    fun todayInfo(data: PersonalData, brigade: Brigade, today: LocalDate = LocalDate.now()): DayInfo =
        dayInfo(data, today.year, today.monthValue, today.dayOfMonth, brigade)

    fun overtimeBreakdown(
        data: PersonalData,
        year: Int,
        month: Int,
        day: Int,
        brigade: Brigade,
    ): OvertimeBreakdown {
        val date = LocalDate.of(year, month, day)
        return OvertimeCalculator.forDay(
            date = date,
            factoryShift = factoryShift(year, month, day, brigade),
            scheduledShift = scheduledShift(data, year, month, day, brigade),
            isVacation = isVacation(data, year, month, day, brigade),
            entry = data.overtimes[otKey(year, month, day, brigade.id)],
            isHoliday = isHoliday(data, year, month, day),
        )
    }

    fun monthOvertimeBreakdown(data: PersonalData, year: Int, month: Int, brigade: Brigade): OvertimeBreakdown {
        var total = OvertimeBreakdown()
        for (day in 1..daysInMonth(year, month)) {
            total += overtimeBreakdown(data, year, month, day, brigade)
        }
        return total
    }

    fun monthOvertimeTotal(data: PersonalData, year: Int, month: Int, brigade: Brigade): Double =
        monthOvertimeBreakdown(data, year, month, brigade).totalHours

    fun yearOvertimeBreakdown(data: PersonalData, year: Int, brigade: Brigade): OvertimeBreakdown {
        var total = OvertimeBreakdown()
        for (month in 1..12) total += monthOvertimeBreakdown(data, year, month, brigade)
        return total
    }

    fun yearOvertimeTotal(data: PersonalData, year: Int, brigade: Brigade): Double =
        yearOvertimeBreakdown(data, year, brigade).totalHours

    fun yearPlannedHours(year: Int, brigade: Brigade): Int =
        (1..12).sumOf { month -> plannedHours(year, month, brigade) }

    fun isSunday(year: Int, month: Int, day: Int): Boolean =
        LocalDate.of(year, month, day).dayOfWeek == DayOfWeek.SUNDAY
}

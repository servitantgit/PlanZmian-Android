package com.grafik.domain.vacation

import com.grafik.domain.Brigade
import com.grafik.domain.PersonalData
import com.grafik.domain.ShiftType
import java.time.LocalDate

/** Pure vacation-quota rules shared by calendar, dashboard and settings. */
object VacationCalculator {

    fun limit(data: PersonalData, brigade: Brigade): Int =
        (data.vacationLimits[brigade.id] ?: DEFAULT_LIMIT).coerceAtLeast(0)

    fun preUsed(data: PersonalData, brigade: Brigade): Int =
        (data.vacationPreUsed[brigade.id] ?: 0).coerceAtLeast(0)

    fun calendarWorkingDaysUsed(
        data: PersonalData,
        year: Int,
        brigade: Brigade,
        factoryShiftAt: (LocalDate) -> ShiftType,
    ): Int {
        return data.vacations[brigade.id].orEmpty().count { key ->
            val date = parseDate(key) ?: return@count false
            date.year == year && factoryShiftAt(date).isWorking
        }
    }

    fun totalUsed(
        data: PersonalData,
        year: Int,
        brigade: Brigade,
        factoryShiftAt: (LocalDate) -> ShiftType,
    ): Int = calendarWorkingDaysUsed(data, year, brigade, factoryShiftAt) + preUsed(data, brigade)

    fun remaining(
        data: PersonalData,
        year: Int,
        brigade: Brigade,
        factoryShiftAt: (LocalDate) -> ShiftType,
    ): Int = (limit(data, brigade) - totalUsed(data, year, brigade, factoryShiftAt)).coerceAtLeast(0)

    fun wouldExceedLimit(
        data: PersonalData,
        date: LocalDate,
        brigade: Brigade,
        factoryShiftAt: (LocalDate) -> ShiftType,
    ): Boolean {
        val key = "${date.year}-${date.monthValue}-${date.dayOfMonth}"
        if (key in data.vacations[brigade.id].orEmpty()) return false
        if (!factoryShiftAt(date).isWorking) return false
        return remaining(data, date.year, brigade, factoryShiftAt) <= 0
    }

    private fun parseDate(key: String): LocalDate? {
        val parts = key.split('-')
        if (parts.size != 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        return runCatching { LocalDate.of(year, month, day) }.getOrNull()
    }

    private const val DEFAULT_LIMIT = 26
}

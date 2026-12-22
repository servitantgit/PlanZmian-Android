package com.grafik.data

import com.grafik.domain.Brigade
import java.time.YearMonth

data class FactoryScheduleYear(
    val year: Int,
    val revision: Int,
    val shifts: Map<Int, Map<String, List<String>>>,
    val plannedHours: Map<Int, Map<String, Int>>,
)

object FactoryScheduleCatalog {
    private val lock = Any()
    @Volatile private var schedules: Map<Int, FactoryScheduleYear> = mapOf(
        Schedule2026.YEAR to FactoryScheduleYear(
            year = Schedule2026.YEAR,
            revision = 0,
            shifts = Schedule2026.shifts,
            plannedHours = Schedule2026.plannedHours,
        ),
        Schedule2027.YEAR to FactoryScheduleYear(
            year = Schedule2027.YEAR,
            revision = 15,
            shifts = Schedule2027.shifts,
            plannedHours = Schedule2027.plannedHours,
        )
    )

    fun year(year: Int): FactoryScheduleYear? = schedules[year]

    fun applyRemote(updates: Map<Int, FactoryScheduleYear>) {
        if (updates.isEmpty()) return
        synchronized(lock) { schedules = schedules + updates }
    }

    fun shiftAt(year: Int, month: Int, day: Int, brigade: Brigade): String? {
        val schedule = schedules[year] ?: return null
        if (month !in 1..12 || day !in 1..YearMonth.of(year, month).lengthOfMonth()) return null
        return schedule.shifts[month]?.get(brigade.id)?.getOrNull(day - 1)
    }

    fun plannedHours(year: Int, month: Int, brigade: Brigade): Int? =
        schedules[year]?.plannedHours?.get(month)?.get(brigade.id)

    fun availableYears(): Set<Int> = schedules.keys
}

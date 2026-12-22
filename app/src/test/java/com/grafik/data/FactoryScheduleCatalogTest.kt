package com.grafik.data

import com.grafik.domain.Brigade
import com.grafik.domain.ScheduleEngine
import com.grafik.domain.ShiftType
import com.grafik.domain.PersonalData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class FactoryScheduleCatalogTest {
    @Test
    fun remoteYearProvidesShiftsAndPlannedHours() {
        val year = 2030
        val shifts = (1..12).associateWith { month ->
            val days = YearMonth.of(year, month).lengthOfMonth()
            listOf(
                "A" to List(days) { "R" },
                "B" to List(days) { "P" },
                "C" to List(days) { "N" },
                "D" to List(days) { "" },
            ).toMap()
        }
        val hours = (1..12).associateWith {
            mapOf("A" to 160, "B" to 168, "C" to 176, "D" to 184)
        }
        FactoryScheduleCatalog.applyRemote(
            mapOf(year to FactoryScheduleYear(year, 1, shifts, hours))
        )

        assertTrue(ScheduleEngine.isScheduleAvailable(year))
        assertEquals(ShiftType.MORNING, ScheduleEngine.factoryShift(year, 1, 1, Brigade.A))
        assertEquals(ShiftType.AFTERNOON, ScheduleEngine.factoryShift(year, 1, 1, Brigade.B))
        assertEquals(ShiftType.NIGHT, ScheduleEngine.factoryShift(year, 1, 1, Brigade.C))
        assertEquals(ShiftType.FREE, ScheduleEngine.factoryShift(year, 1, 1, Brigade.D))
        assertEquals(160, ScheduleEngine.plannedHours(year, 1, Brigade.A))
        assertEquals(1920, ScheduleEngine.yearPlannedHours(year, Brigade.A))
    }

    @Test
    fun bundledScheduleRemainsAvailableAsFallback() {
        assertEquals(ShiftType.MORNING, ScheduleEngine.factoryShift(2026, 1, 11, Brigade.A))
        assertEquals(168, ScheduleEngine.plannedHours(2026, 1, Brigade.A))
    }

    @Test
    fun bundled2027ScheduleIsCompleteFallback() {
        assertTrue(ScheduleEngine.isScheduleAvailable(2027))
        for (month in 1..12) {
            val days = YearMonth.of(2027, month).lengthOfMonth()
            for (brigade in Brigade.entries) {
                assertEquals(days, Schedule2027.shifts[month]?.get(brigade.id)?.size)
                assertTrue((Schedule2027.plannedHours[month]?.get(brigade.id) ?: 0) > 0)
            }
        }
        assertEquals(160, ScheduleEngine.plannedHours(2027, 1, Brigade.A))
        assertEquals(136, ScheduleEngine.plannedHours(2027, 12, Brigade.D))
    }

    @Test
    fun missingYearIsUnknownAndNeverPresentedAsDayOff() {
        val missingYear = 2099

        assertNull(FactoryScheduleCatalog.year(missingYear))
        assertFalse(ScheduleEngine.isScheduleAvailable(missingYear))
        assertEquals(ShiftType.UNKNOWN, ScheduleEngine.factoryShift(missingYear, 1, 1, Brigade.A))
        assertEquals(ShiftType.UNKNOWN, ScheduleEngine.effectiveShift(PersonalData(), missingYear, 1, 1, Brigade.A))
        assertEquals(0, ScheduleEngine.plannedHours(missingYear, 1, Brigade.A))
    }

    @Test
    fun invalidDateInAvailableYearIsUnknownNotFree() {
        assertTrue(ScheduleEngine.isScheduleAvailable(2030))
        assertEquals(ShiftType.UNKNOWN, ScheduleEngine.factoryShift(2030, 2, 30, Brigade.A))
    }

    @Test
    fun personalCustomShiftStillWorksWithoutFactorySchedule() {
        val personal = PersonalData(customShifts = mapOf("2099-1-1-A" to "R"))

        assertEquals(ShiftType.UNKNOWN, ScheduleEngine.factoryShift(2099, 1, 1, Brigade.A))
        assertEquals(ShiftType.MORNING, ScheduleEngine.effectiveShift(personal, 2099, 1, 1, Brigade.A))
    }
    @Test
    fun daysUntilFreeIsUnknownWhenFactoryScheduleIsUnavailable() {
        val missingDate = LocalDate.of(2099, 1, 1)

        assertNull(ScheduleEngine.daysUntilFree(PersonalData(), Brigade.A, missingDate))
    }

    @Test
    fun daysUntilFreeStillCountsKnownWorkingDays() {
        val from = LocalDate.of(2026, 1, 11)

        assertEquals(4, ScheduleEngine.daysUntilFree(PersonalData(), Brigade.A, from))
    }
    @Test
    fun vacationQuotaUsesPersonalShiftOverridesRatherThanOnlyFactoryShift() {
        val year = 2028
        val shifts = (1..12).associateWith { month ->
            val days = YearMonth.of(year, month).lengthOfMonth()
            mapOf(
                "A" to List(days) { "R" },
                "B" to List(days) { "P" },
                "C" to List(days) { "N" },
                "D" to List(days) { "" },
            )
        }
        val hours = (1..12).associateWith {
            mapOf("A" to 160, "B" to 160, "C" to 160, "D" to 0)
        }
        FactoryScheduleCatalog.applyRemote(
            mapOf(year to FactoryScheduleYear(year, 1, shifts, hours))
        )
        val personal = PersonalData(
            vacations = mapOf("A" to listOf("2028-1-1", "2028-1-2")),
            customShifts = mapOf(
                "2028-1-1-A" to "",
                "2028-1-2-A" to "P",
            ),
            vacationLimits = mapOf("A" to 2),
        )

        assertEquals(1, ScheduleEngine.vacationWorkingDaysUsed(personal, year, Brigade.A))
        assertEquals(1, ScheduleEngine.vacationRemaining(personal, year, Brigade.A))
    }

}

package com.grafik.data

import com.grafik.domain.Brigade
import com.grafik.domain.ScheduleEngine
import com.grafik.domain.ShiftType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.YearMonth

class FactoryScheduleCatalogTest {
    @Test
    fun remoteYearProvidesShiftsAndPlannedHours() {
        val year = 2027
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
    fun missingYearHasNoCatalogEntry() {
        assertNull(FactoryScheduleCatalog.year(2099))
    }
}

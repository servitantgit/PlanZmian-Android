package com.grafik.domain.export

import com.grafik.domain.Brigade
import com.grafik.domain.PersonalData
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IcsExporterTest {

    @Test
    fun exportsPersonalShiftOverridesAndNightShiftAcrossMidnight() {
        val data = PersonalData(
            vacations = mapOf("A" to listOf("2026-1-11", "2026-1-12")),
            customShifts = mapOf(
                "2026-1-13-A" to "N",
            ),
        )

        val ics = IcsExporter.build(data, 2026, Brigade.A)

        assertTrue(ics.contains("UID:2026-1-13-A@planzmian"))
        assertTrue(ics.contains("DTSTART:20260113T220000"))
        assertTrue(ics.contains("DTEND:20260114T060000"))
        assertTrue(ics.contains("SUMMARY:N - Brygada A"))
    }

    @Test
    fun vacationSuppressesShiftEventAndCreatesAllDayVacationEvent() {
        val data = PersonalData(
            vacations = mapOf("A" to listOf("2026-1-11", "2026-1-12")),
        )

        val ics = IcsExporter.build(data, 2026, Brigade.A)

        assertTrue(ics.contains("UID:urlop-2026-1-11-A@planzmian"))
        assertTrue(ics.contains("DTSTART;VALUE=DATE:20260111"))
        assertTrue(ics.contains("DTEND;VALUE=DATE:20260112"))
        assertTrue(ics.contains("SUMMARY:🌴 URLOP - Brygada A"))
        assertFalse(ics.contains("DTSTART:20260111T060000"))
    }

    @Test
    fun exportContainsCalendarBoundariesAndCrLf() {
        val ics = IcsExporter.build(PersonalData(), 2026, Brigade.A)

        assertTrue(ics.startsWith("BEGIN:VCALENDAR\r\nVERSION:2.0"))
        assertTrue(ics.endsWith("END:VCALENDAR\r\n"))
    }
}

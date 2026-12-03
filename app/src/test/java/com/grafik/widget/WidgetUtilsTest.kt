package com.grafik.widget

import com.grafik.domain.OvertimeEntry
import com.grafik.domain.PersonalData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetUtilsTest {

    @Test
    fun privacyModeHidesPersonalScheduleDetailsFromWidgets() {
        val personal = PersonalData(
            vacations = mapOf("A" to listOf("2026-12-04")),
            overtimes = mapOf("2026-12-04-A" to OvertimeEntry(beforeHours = 1.0)),
            customShifts = mapOf("2026-12-04-A" to "N"),
            myBrigadeId = "B",
            privacyMode = true,
        )

        val displayed = widgetDisplayData(personal)

        assertTrue(displayed.vacations.isEmpty())
        assertTrue(displayed.overtimes.isEmpty())
        assertTrue(displayed.customShifts.isEmpty())
        assertEquals("B", displayed.myBrigadeId)
        assertTrue(displayed.privacyMode)
    }

    @Test
    fun privacyModeDisabledKeepsOriginalWidgetData() {
        val personal = PersonalData(
            customShifts = mapOf("2026-12-04-A" to "N"),
            privacyMode = false,
        )

        assertSame(personal, widgetDisplayData(personal))
    }
}

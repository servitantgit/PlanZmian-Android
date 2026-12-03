package com.grafik.ui.export

import com.grafik.domain.AppView
import com.grafik.domain.PersonalData
import com.grafik.domain.Brigade
import com.grafik.ui.UiState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SchedulePrintHtmlTest {

    @Test
    fun monthPrintIncludesSelectedMonthAndShiftRows() {
        val html = SchedulePrintHtml.build(
            UiState(view = AppView.MONTH, year = 2026, month = 1, brigade = Brigade.A, language = "en"),
        )

        assertTrue(html.contains("<h2>2026-01</h2>"))
        assertTrue(html.contains("11.01.2026"))
        assertTrue(html.contains("<th>Date</th>"))
    }

    @Test
    fun printEscapesNotesAndHidesPersonalDataInPrivacyMode() {
        val note = "<script>alert('x')</script>"
        val normal = SchedulePrintHtml.build(
            UiState(
                view = AppView.MONTH,
                year = 2026,
                month = 1,
                brigade = Brigade.A,
                personal = PersonalData(notes = mapOf("2026-1-11" to note)),
            ),
        )
        val privateHtml = SchedulePrintHtml.build(
            UiState(
                view = AppView.MONTH,
                year = 2026,
                month = 1,
                brigade = Brigade.A,
                personal = PersonalData(notes = mapOf("2026-1-11" to note), privacyMode = true),
            ),
        )

        assertTrue(normal.contains("&lt;script&gt;"))
        assertFalse(normal.contains("<script>alert"))
        assertFalse(privateHtml.contains("alert"))
        assertFalse(privateHtml.contains("<th>Note</th>"))
    }

    @Test
    fun yearModePrintIncludesAllTwelveMonths() {
        val html = SchedulePrintHtml.build(
            UiState(
                view = AppView.TABLE,
                year = 2026,
                month = 1,
                brigade = Brigade.B,
                isYearMode = true,
            ),
        )

        assertTrue(html.contains("<h2>2026-01</h2>"))
        assertTrue(html.contains("<h2>2026-12</h2>"))
    }

    @Test
    fun dashboardPrintContainsSevenDaysFromCurrentWeek() {
        val html = SchedulePrintHtml.build(
            UiState(view = AppView.DASHBOARD, year = 2026, month = 1, brigade = Brigade.A),
            today = LocalDate.of(2026, 1, 14),
        )

        assertTrue(html.contains("12.01.2026"))
        assertTrue(html.contains("18.01.2026"))
        assertFalse(html.contains("19.01.2026"))
    }
}

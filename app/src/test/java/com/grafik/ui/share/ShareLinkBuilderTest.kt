package com.grafik.ui.share

import com.grafik.domain.AppView
import com.grafik.domain.Brigade
import com.grafik.ui.UiState
import org.junit.Assert.assertEquals
import org.junit.Test

class ShareLinkBuilderTest {

    @Test
    fun monthLinkIncludesSelectedDayAndBrigade() {
        val state = UiState(
            view = AppView.MONTH,
            year = 2027,
            month = 4,
            selectedDay = 12,
            brigade = Brigade.C,
        )

        assertEquals(
            "https://planzmian.pages.dev/?view=month&y=2027&m=4&d=12&brig=C",
            ShareLinkBuilder.build(state),
        )
    }

    @Test
    fun monthYearModeOmitsMonthAndDay() {
        val state = UiState(
            view = AppView.MONTH,
            year = 2027,
            month = 4,
            selectedDay = 12,
            brigade = Brigade.B,
            isYearMode = true,
        )

        assertEquals(
            "https://planzmian.pages.dev/?view=month&y=2027&rok=1&brig=B",
            ShareLinkBuilder.build(state),
        )
    }

    @Test
    fun tableLinkOmitsBrigadeLikeWebShareUrl() {
        val state = UiState(
            view = AppView.TABLE,
            year = 2027,
            month = 4,
            brigade = Brigade.D,
        )

        assertEquals(
            "https://planzmian.pages.dev/?view=table&y=2027&m=4",
            ShareLinkBuilder.build(state),
        )
    }

    @Test
    fun dashboardLinkContainsOnlyDashboardContext() {
        val state = UiState(
            view = AppView.DASHBOARD,
            year = 2027,
            month = 4,
            selectedDay = 12,
            brigade = Brigade.A,
        )

        assertEquals(
            "https://planzmian.pages.dev/?view=dashboard&y=2027&brig=A",
            ShareLinkBuilder.build(state),
        )
    }
    @Test
    fun tableYearModeOmitsMonthAndBrigade() {
        val state = UiState(
            view = AppView.TABLE,
            year = 2027,
            month = 4,
            brigade = Brigade.D,
            isYearMode = true,
        )

        assertEquals(
            "https://planzmian.pages.dev/?view=table&y=2027&rok=1",
            ShareLinkBuilder.build(state),
        )
    }

}

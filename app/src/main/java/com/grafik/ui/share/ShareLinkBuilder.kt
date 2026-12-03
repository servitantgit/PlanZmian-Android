package com.grafik.ui.share

import com.grafik.domain.AppView
import com.grafik.ui.UiState

/** Builds the same contextual URL parameters as the PlanZmian web Share Center. */
object ShareLinkBuilder {
    const val BASE_URL = "https://planzmian.pages.dev/"

    fun build(state: UiState): String {
        val view = when (state.view) {
            AppView.DASHBOARD -> "dashboard"
            AppView.MONTH -> "month"
            AppView.TABLE -> "table"
            else -> "dashboard"
        }
        val params = mutableListOf(
            "view=" + view,
            "y=" + state.year,
        )

        val hasYearMode = state.isYearMode && (view == "month" || view == "table")
        if (hasYearMode) params += "rok=1"

        if ((view == "month" || view == "table") && !hasYearMode) {
            params += "m=" + state.month
        }
        if (view == "month" && state.selectedDay != null && !hasYearMode) {
            params += "d=" + state.selectedDay
        }
        if (view != "table") {
            params += "brig=" + state.brigade.id
        }

        return BASE_URL + "?" + params.joinToString("&")
    }
}

package com.grafik.widget

import android.content.Context
import androidx.glance.appwidget.updateAll

object WidgetUpdateHelper {
    suspend fun updateAllWidgets(context: Context) {
        DayWidget().updateAll(context)
        WeekWidget().updateAll(context)
        MonthWidget().updateAll(context)
        ShiftWidget().updateAll(context)
        HandoffWidget().updateAll(context)
    }
}

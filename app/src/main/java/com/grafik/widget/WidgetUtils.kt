package com.grafik.widget

import androidx.compose.ui.graphics.Color
import androidx.glance.color.ColorProvider
import com.grafik.domain.PersonalData

/**
 * A stable way to get a White ColorProvider that Glance can serialize to RemoteViews.
 */
val WhiteProvider = ColorProvider(day = Color.White, night = Color.White)
val TodayProvider = ColorProvider(day = Color(0xFFF39C12L), night = Color(0xFFF39C12L))
val TransparentProvider = ColorProvider(day = Color.Transparent, night = Color.Transparent)
val WidgetBackground = ColorProvider(day = Color(0x80000000), night = Color(0x80000000))

/**
 * Returns the data that widgets are allowed to display.
 * Privacy mode keeps factory shifts visible but hides personal schedule overlays and overtime.
 */
fun widgetDisplayData(personal: PersonalData): PersonalData =
    if (!personal.privacyMode) personal
    else personal.copy(
        vacations = emptyMap(),
        overtimes = emptyMap(),
        customShifts = emptyMap(),
    )

fun getShiftColor(shift: com.grafik.domain.ShiftType): Color = when (shift) {
    com.grafik.domain.ShiftType.MORNING -> Color(0xFFF1C40FL)
    com.grafik.domain.ShiftType.AFTERNOON -> Color(0xFF2ECC71L)
    com.grafik.domain.ShiftType.NIGHT -> Color(0xFF3498DBL)
    com.grafik.domain.ShiftType.VACATION -> Color(0xFF1ABC9CL)
    else -> Color(0xFF34495EL)
}

fun overtimeColor(rate: Int): Color = when (rate) {
    200 -> Color(0xFFE74C3CL) // red
    100 -> Color(0xFF9B59B6L) // purple
    else -> Color(0xFF95A5A6L) // gray (50%)
}

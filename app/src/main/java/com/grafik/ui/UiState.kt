package com.grafik.ui

import androidx.compose.ui.graphics.Color
import com.grafik.domain.AppView
import com.grafik.domain.Brigade
import com.grafik.domain.DayInfo
import com.grafik.domain.HandoffCell
import com.grafik.domain.HandoffLogic
import com.grafik.domain.PersonalData
import com.grafik.domain.ScheduleEngine
import com.grafik.domain.ShiftType
import java.time.LocalDate

data class UiState(
    val brigade: Brigade = Brigade.A,
    val personal: PersonalData = PersonalData(),
    val language: String = "uk",
    val view: AppView = AppView.DASHBOARD,
    val year: Int = LocalDate.now().year,
    val month: Int = LocalDate.now().monthValue,
    val selectedDay: Int? = null,
    val vacationWarning: String? = null,
    val isYearMode: Boolean = false,
    val isEditMode: Boolean = false,
    val editBrush: String? = null,
    val isOvertimeEditMode: Boolean = false,
    val otDefaultBefore: Double? = null,
    val otDefaultAfter: Double? = null,
    val otDefaultWeekend: Double? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val userEmail: String? = null,
    val settingsSubScreen: String = "main"
) {
    val isAdmin: Boolean get() = userEmail == "servitant@gmail.com"

    val today: DayInfo
        get() = ScheduleEngine.todayInfo(personal, brigade)

    fun getMonthDays(m: Int): List<DayInfo> = (1..ScheduleEngine.daysInMonth(year, m)).map {
        ScheduleEngine.dayInfo(personal, year, m, it, brigade)
    }

    val monthDays: List<DayInfo> get() = getMonthDays(month)

    val vacationUsedWorking: Int get() = ScheduleEngine.vacationWorkingDaysUsed(personal, year, brigade)
    val vacationUsedTotal: Int get() = ScheduleEngine.vacationTotalUsed(personal, year, brigade)
    val vacationPreUsed: Int get() = ScheduleEngine.vacationPreUsed(personal, brigade)
    val vacationLimit: Int get() = ScheduleEngine.vacationLimit(personal, brigade)
    val vacationLeft: Int get() = ScheduleEngine.vacationRemaining(personal, year, brigade)
    val isScheduleAvailable: Boolean get() = ScheduleEngine.isScheduleAvailable(year)
    val plannedHours: Int get() = ScheduleEngine.plannedHours(year, month, brigade)
    val monthOvertime: Double get() = ScheduleEngine.monthOvertimeTotal(personal, year, month, brigade)

    fun shiftColor(type: ShiftType): Color {
        val custom = personal.customColors[type.code]
        if (custom != null) return Color(custom)
        return when (type) {
            ShiftType.MORNING -> Color(0xFFF1C40FL)
            ShiftType.AFTERNOON -> Color(0xFF2ECC71L)
            ShiftType.NIGHT -> Color(0xFF3498DBL)
            ShiftType.VACATION -> Color(0xFF1ABC9CL)
            ShiftType.FREE -> Color(0xFF34495EL)
            ShiftType.UNKNOWN -> Color(0xFF7F8C8DL)
        }
    }

    /** Overtime rate color: +50% gray, +100% purple, +200% red (matches design). */
    fun overtimeRateColor(rate: Int): Color = when (rate) {
        200 -> Color(0xFFE74C3CL) // red
        100 -> Color(0xFF9B59B6L) // purple
        else -> Color(0xFF95A5A6L) // gray (50%)
    }

    /** SHIFT HANDOFF FLOW chain around the given day. */
    fun handoffFor(year: Int, month: Int, day: Int): List<HandoffCell> =
        HandoffLogic.chain(personal, brigade, LocalDate.of(year, month, day))

    /** SHIFT HANDOFF FLOW chain around today. */
    val todayHandoff: List<HandoffCell>
        get() = HandoffLogic.chain(personal, brigade, LocalDate.now())
}

enum class ThemeMode { LIGHT, DARK, SYSTEM }
enum class CellSkin { FULL_FILL, CALM_STRIP, COLORED_OUTLINE }

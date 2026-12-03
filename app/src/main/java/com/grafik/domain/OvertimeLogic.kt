package com.grafik.domain

/**
 * Auto overtime rate categories — mirrors js/overtime-logic.js.
 */
object OvertimeLogic {

    enum class Rate(val percent: Int, val label: String) {
        P50(50, "+50%"),
        P100(100, "+100%"),
        P200(200, "+200%");

        companion object {
            fun fromPercent(p: Int): Rate = entries.firstOrNull { it.percent == p } ?: P50
        }
    }

    fun suggestRate(
        factoryShift: ShiftType,
        isSunday: Boolean,
        isHoliday: Boolean = false,
    ): Rate {
        if (isHoliday) return Rate.P200
        if (isSunday || factoryShift == ShiftType.FREE) return Rate.P100
        return Rate.P50
    }

    fun suggestForDay(
        year: Int,
        month: Int,
        day: Int,
        factoryShift: ShiftType,
        isHoliday: Boolean = false,
    ): Rate =
        suggestRate(
            factoryShift = factoryShift,
            isSunday = ScheduleEngine.isSunday(year, month, day),
            isHoliday = isHoliday,
        )

    fun totalHours(entry: OvertimeEntry?): Double {
        if (entry == null) return 0.0
        return (entry.beforeHours ?: 0.0) + (entry.afterHours ?: 0.0)
    }
}

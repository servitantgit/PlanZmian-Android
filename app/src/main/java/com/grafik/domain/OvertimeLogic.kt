package com.grafik.domain

import com.grafik.domain.overtime.OvertimeCalculator

/** Small compatibility-free entry point for overtime totals used by UI code. */
object OvertimeLogic {
    fun totalHours(entry: OvertimeEntry?): Double = OvertimeCalculator.totalHours(entry)
}

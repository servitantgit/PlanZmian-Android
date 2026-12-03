package com.grafik.domain

import com.grafik.domain.overtime.OvertimeBreakdown
import com.grafik.domain.overtime.OvertimeCalculator
import com.grafik.domain.overtime.OvertimePosition
import java.time.LocalDate

/**
 * Cells of the "SHIFT HANDOFF FLOW" chain, in display order.
 *
 * The chain traces the continuous shift rotation around a reference day
 * ([ref]) for the user's brigade:
 *   PREV_SHIFT → OT_BEFORE? → CURRENT_SHIFT → OT_AFTER? → NEXT_SHIFT → TOMORROW
 * Overtime cells are inserted only when the corresponding hours exist.
 */
enum class HandoffCellType { PREV_SHIFT, OT_BEFORE, CURRENT_SHIFT, OT_AFTER, NEXT_SHIFT, TOMORROW }

data class HandoffCell(
    val type: HandoffCellType,
    val date: LocalDate,
    val shift: ShiftType,
    /** The brigade whose shift is shown for PREV_SHIFT / NEXT_SHIFT cells; null for own cells. */
    val brigade: Brigade? = null,
    val overtime: OvertimeEntry? = null,
    val overtimeBreakdown: OvertimeBreakdown? = null,
    /** i18n key of the relative day label ("relYest"/"relToday"/"relTmrw"), or null. */
    val tagKey: String? = null,
) {
    val isOvertime: Boolean get() = type == HandoffCellType.OT_BEFORE || type == HandoffCellType.OT_AFTER
}

object HandoffLogic {

    fun chain(data: PersonalData, brigade: Brigade, ref: LocalDate): List<HandoffCell> {
        val cells = mutableListOf<HandoffCell>()
        val current = ScheduleEngine.dayInfo(data, ref.year, ref.monthValue, ref.dayOfMonth, brigade)
        val currentShift = current.effectiveShift

        // 1. Previous shift (the slot that hands off to mine).
        if (currentShift.isWorking) {
            val (prevType, prevDate) = when (currentShift) {
                ShiftType.MORNING -> ShiftType.NIGHT to ref.minusDays(1) // night that ended this morning
                ShiftType.AFTERNOON -> ShiftType.MORNING to ref
                ShiftType.NIGHT -> ShiftType.AFTERNOON to ref
                else -> null to ref
            }
            if (prevType != null) {
                val prevBrigade = findBrigade(data, prevType, prevDate, brigade)
                cells += HandoffCell(
                    type = HandoffCellType.PREV_SHIFT,
                    date = prevDate,
                    shift = prevType,
                    brigade = prevBrigade,
                    tagKey = relativeTagKey(prevDate, ref),
                )
            }
        }

        // 2. Overtime before the shift (if any).
        (current.overtime?.takeIf { (it.beforeHours ?: 0.0) > 0 })?.let {
            cells += HandoffCell(
                type = HandoffCellType.OT_BEFORE,
                date = ref,
                shift = currentShift,
                overtime = it,
                overtimeBreakdown = OvertimeCalculator.categorize(ref, currentShift, OvertimePosition.BEFORE, it.beforeHours ?: 0.0, current.holiday != null),
            )
        }

        // 3. Current shift.
        cells += HandoffCell(
            type = HandoffCellType.CURRENT_SHIFT,
            date = ref,
            shift = currentShift,
            brigade = brigade,
            tagKey = relativeTagKey(ref, ref),
        )

        // 4. Overtime after the shift (if any).
        (current.overtime?.takeIf { (it.afterHours ?: 0.0) > 0 })?.let {
            cells += HandoffCell(
                type = HandoffCellType.OT_AFTER,
                date = ref,
                shift = currentShift,
                overtime = it,
                overtimeBreakdown = OvertimeCalculator.categorize(ref, currentShift, OvertimePosition.AFTER, it.afterHours ?: 0.0, current.holiday != null),
            )
        }

        // 5. Next shift (the slot that takes over from mine).
        if (currentShift.isWorking) {
            val (nextType, nextDate) = when (currentShift) {
                ShiftType.MORNING -> ShiftType.AFTERNOON to ref
                ShiftType.AFTERNOON -> ShiftType.NIGHT to ref
                ShiftType.NIGHT -> ShiftType.MORNING to ref.plusDays(1) // morning after this night
                else -> null to ref
            }
            if (nextType != null) {
                val nextBrigade = findBrigade(data, nextType, nextDate, brigade)
                cells += HandoffCell(
                    type = HandoffCellType.NEXT_SHIFT,
                    date = nextDate,
                    shift = nextType,
                    brigade = nextBrigade,
                    tagKey = relativeTagKey(nextDate, ref),
                )
            }
        }

        // 6. Tomorrow: own shift or day off.
        val tomorrow = ref.plusDays(1)
        val tomorrowInfo = ScheduleEngine.dayInfo(data, tomorrow.year, tomorrow.monthValue, tomorrow.dayOfMonth, brigade)
        cells += HandoffCell(
            type = HandoffCellType.TOMORROW,
            date = tomorrow,
            shift = tomorrowInfo.effectiveShift,
            brigade = brigade,
            tagKey = relativeTagKey(tomorrow, ref),
        )

        return cells
    }

    /** Find a brigade (ideally not [exclude]) whose scheduled shift equals [shift] on [date]. Vacation is an overlay, not a change to the shift rotation. */
    private fun findBrigade(data: PersonalData, shift: ShiftType, date: LocalDate, exclude: Brigade): Brigade? {
        val other = Brigade.entries.firstOrNull { b ->
            b != exclude &&
                ScheduleEngine.scheduledShift(data, date.year, date.monthValue, date.dayOfMonth, b) == shift
        }
        if (other != null) return other
        return Brigade.entries.firstOrNull { b ->
            ScheduleEngine.dayInfo(data, date.year, date.monthValue, date.dayOfMonth, b).effectiveShift == shift
        }
    }

    fun relativeTagKey(date: LocalDate, ref: LocalDate): String? = when {
        date == ref.minusDays(1) -> "relYest"
        date == ref -> "relToday"
        date == ref.plusDays(1) -> "relTmrw"
        else -> null
    }
}

package com.grafik.domain.vacation

import com.grafik.domain.Brigade
import com.grafik.domain.PersonalData
import com.grafik.domain.ShiftType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class VacationCalculatorTest {

    private val brigade = Brigade.A
    private val shifts = mapOf(
        LocalDate.of(2026, 1, 1) to ShiftType.MORNING,
        LocalDate.of(2026, 1, 2) to ShiftType.FREE,
        LocalDate.of(2026, 1, 3) to ShiftType.NIGHT,
    )

    private val shiftAt: (LocalDate) -> ShiftType = { shifts[it] ?: ShiftType.UNKNOWN }

    @Test
    fun countsOnlyVacationDatesThatFallOnFactoryWorkingShifts() {
        val data = PersonalData(vacations = mapOf("A" to listOf("2026-1-1", "2026-1-2", "2025-12-31", "bad-date")))

        assertEquals(1, VacationCalculator.calendarWorkingDaysUsed(data, 2026, brigade, shiftAt))
    }

    @Test
    fun preUsedDaysAreAddedToCalendarUsageAndReduceRemainingQuota() {
        val data = PersonalData(
            vacations = mapOf("A" to listOf("2026-1-1", "2026-1-3")),
            vacationLimits = mapOf("A" to 26),
            vacationPreUsed = mapOf("A" to 5),
        )

        assertEquals(2, VacationCalculator.calendarWorkingDaysUsed(data, 2026, brigade, shiftAt))
        assertEquals(7, VacationCalculator.totalUsed(data, 2026, brigade, shiftAt))
        assertEquals(19, VacationCalculator.remaining(data, 2026, brigade, shiftAt))
    }

    @Test
    fun vacationLimitAndPreUsedValuesCannotBeNegative() {
        val data = PersonalData(
            vacationLimits = mapOf("A" to -3),
            vacationPreUsed = mapOf("A" to -2),
        )

        assertEquals(0, VacationCalculator.limit(data, brigade))
        assertEquals(0, VacationCalculator.preUsed(data, brigade))
    }

    @Test
    fun addingVacationOnFreeDayDoesNotConsumeQuota() {
        val data = PersonalData(vacationLimits = mapOf("A" to 0))

        assertFalse(VacationCalculator.wouldExceedLimit(data, LocalDate.of(2026, 1, 2), brigade, shiftAt))
        assertTrue(VacationCalculator.wouldExceedLimit(data, LocalDate.of(2026, 1, 1), brigade, shiftAt))
    }

    @Test
    fun removingExistingVacationNeverExceedsQuota() {
        val data = PersonalData(vacations = mapOf("A" to listOf("2026-1-1")), vacationLimits = mapOf("A" to 0))

        assertFalse(VacationCalculator.wouldExceedLimit(data, LocalDate.of(2026, 1, 1), brigade, shiftAt))
    }
}

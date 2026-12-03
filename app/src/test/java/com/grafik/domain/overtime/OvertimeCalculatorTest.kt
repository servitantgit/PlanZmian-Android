package com.grafik.domain.overtime

import com.grafik.domain.OvertimeEntry
import com.grafik.domain.ShiftType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class OvertimeCalculatorTest {

    @Test
    fun classifiesBeforeAndAfterByActualMinuteOfDay() {
        val date = LocalDate.of(2026, 3, 4)
        assertEquals(OvertimeBreakdown(h100 = 2.0), OvertimeCalculator.categorize(date, ShiftType.MORNING, OvertimePosition.BEFORE, 2.0, false))
        assertEquals(OvertimeBreakdown(h50 = 2.0), OvertimeCalculator.categorize(date, ShiftType.MORNING, OvertimePosition.AFTER, 2.0, false))
        assertEquals(OvertimeBreakdown(h100 = 1.5), OvertimeCalculator.categorize(date, ShiftType.AFTERNOON, OvertimePosition.AFTER, 1.5, false))
        assertEquals(OvertimeBreakdown(h50 = 2.0), OvertimeCalculator.categorize(date, ShiftType.NIGHT, OvertimePosition.AFTER, 2.0, false))
    }

    @Test
    fun holidayOverridesNightAndWeekendRates() {
        val date = LocalDate.of(2026, 5, 1)
        assertEquals(OvertimeBreakdown(h200 = 3.5), OvertimeCalculator.categorize(date, ShiftType.MORNING, OvertimePosition.BEFORE, 3.5, true))
        assertEquals(OvertimeBreakdown(h200 = 8.0), OvertimeCalculator.categorize(date, null, OvertimePosition.WEEKEND, 8.0, true))
    }

    @Test
    fun weekendHoursArePlus100OnAnyNonHolidayDay() {
        val weekday = LocalDate.of(2026, 3, 4)
        assertEquals(OvertimeBreakdown(h100 = 5.5), OvertimeCalculator.categorize(weekday, null, OvertimePosition.WEEKEND, 5.5, false))
    }

    @Test
    fun fractionalHoursAreMinuteAccurateAndTimeRangesWrapMidnight() {
        val date = LocalDate.of(2026, 3, 4)
        assertEquals(OvertimeBreakdown(h50 = 0.5), OvertimeCalculator.categorize(date, ShiftType.MORNING, OvertimePosition.AFTER, 0.5, false))
        assertEquals(OvertimeTimeRange(22 * 60, 23 * 60 + 30), OvertimeCalculator.timeRange(ShiftType.AFTERNOON, OvertimePosition.AFTER, 1.5))
        assertEquals(OvertimeTimeRange(4 * 60 + 30, 6 * 60), OvertimeCalculator.timeRange(ShiftType.MORNING, OvertimePosition.BEFORE, 1.5))
        assertNull(OvertimeCalculator.timeRange(ShiftType.MORNING, OvertimePosition.WEEKEND, 2.0))
    }

    @Test
    fun addedShiftOnFactoryFreeSundayOrHolidayAddsEightHoursAutomatically() {
        val sunday = LocalDate.of(2026, 1, 4)
        val holiday = LocalDate.of(2026, 5, 1)
        val weekday = LocalDate.of(2026, 3, 4)

        assertEquals(
            OvertimeBreakdown(h100 = 8.0),
            OvertimeCalculator.forDay(sunday, ShiftType.FREE, ShiftType.MORNING, false, null, false),
        )
        assertEquals(
            OvertimeBreakdown(h200 = 8.0),
            OvertimeCalculator.forDay(holiday, ShiftType.FREE, ShiftType.NIGHT, false, null, true),
        )
        assertEquals(
            OvertimeBreakdown(),
            OvertimeCalculator.forDay(weekday, ShiftType.FREE, ShiftType.AFTERNOON, false, null, false),
        )
    }

    @Test
    fun vacationAndWeekendHoursSuppressAutomaticExtraShift() {
        val sunday = LocalDate.of(2026, 1, 4)
        assertEquals(
            OvertimeBreakdown(),
            OvertimeCalculator.forDay(sunday, ShiftType.FREE, ShiftType.MORNING, true, null, false),
        )
        assertEquals(
            OvertimeBreakdown(h100 = 4.0),
            OvertimeCalculator.forDay(sunday, ShiftType.FREE, ShiftType.MORNING, false, OvertimeEntry(weekendHours = 4.0), false),
        )
    }

    @Test
    fun totalHoursIncludesBeforeAfterAndWeekendEntries() {
        assertEquals(7.5, OvertimeCalculator.totalHours(OvertimeEntry(1.5, 2.0, 4.0)), 0.0001)
    }
    @Test
    fun enforcesWebDurationLimits() {
        assertTrue(OvertimeCalculator.isValidWeekendHours(null))
        assertTrue(OvertimeCalculator.isValidWeekendHours(0.5))
        assertTrue(OvertimeCalculator.isValidWeekendHours(24.0))
        assertFalse(OvertimeCalculator.isValidWeekendHours(0.25))
        assertFalse(OvertimeCalculator.isValidWeekendHours(24.5))

        assertTrue(OvertimeCalculator.isValidBeforeAfterHours(null))
        assertTrue(OvertimeCalculator.isValidBeforeAfterHours(0.5))
        assertTrue(OvertimeCalculator.isValidBeforeAfterHours(5.0))
        assertFalse(OvertimeCalculator.isValidBeforeAfterHours(5.5))
    }

    @Test
    fun sundayDoesNotChangeNormalFourBrigadeDayAndNightRates() {
        val sunday = LocalDate.of(2026, 1, 4)
        assertEquals(
            OvertimeBreakdown(h50 = 2.0),
            OvertimeCalculator.categorize(sunday, ShiftType.MORNING, OvertimePosition.AFTER, 2.0, false),
        )
        assertEquals(
            OvertimeBreakdown(h100 = 1.0),
            OvertimeCalculator.categorize(sunday, ShiftType.AFTERNOON, OvertimePosition.AFTER, 1.0, false),
        )
    }

    @Test
    fun addedShiftOnSaturdayDoesNotCreateAutomaticOvertime() {
        val saturday = LocalDate.of(2026, 1, 3)
        assertEquals(
            OvertimeBreakdown(),
            OvertimeCalculator.forDay(saturday, ShiftType.FREE, ShiftType.MORNING, false, null, false),
        )
    }

    @Test
    fun zeroAndInvalidDurationsProduceNoOvertime() {
        val date = LocalDate.of(2026, 3, 4)
        assertEquals(OvertimeBreakdown(), OvertimeCalculator.categorize(date, ShiftType.MORNING, OvertimePosition.AFTER, 0.0, false))
        assertEquals(OvertimeBreakdown(), OvertimeCalculator.categorize(date, ShiftType.MORNING, OvertimePosition.AFTER, Double.NaN, false))
    }

    @Test
    fun addedSundayShiftCanAlsoHaveBeforeOrAfterOvertime() {
        val sunday = LocalDate.of(2026, 1, 4)
        assertEquals(
            OvertimeBreakdown(h100 = 9.0),
            OvertimeCalculator.forDay(
                sunday,
                ShiftType.FREE,
                ShiftType.MORNING,
                false,
                OvertimeEntry(beforeHours = 1.0),
                false,
            ),
        )
    }

}

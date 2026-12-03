package com.grafik.domain.schedule

import com.grafik.domain.ShiftType
import org.junit.Assert.assertEquals
import org.junit.Test

class ShiftResolverTest {

    @Test
    fun absentOverrideUsesFactoryShift() {
        assertEquals(ShiftType.MORNING, ShiftResolver.withoutVacation(ShiftType.MORNING, null))
    }

    @Test
    fun emptyOverrideMeansExplicitDayOff() {
        assertEquals(ShiftType.FREE, ShiftResolver.withoutVacation(ShiftType.MORNING, ""))
    }

    @Test
    fun personalOverrideReplacesFactoryShift() {
        assertEquals(ShiftType.NIGHT, ShiftResolver.withoutVacation(ShiftType.MORNING, "N"))
    }

    @Test
    fun vacationOverlaysButDoesNotEraseUnderlyingShift() {
        assertEquals(ShiftType.VACATION, ShiftResolver.effective(ShiftType.MORNING, "P", true))
        assertEquals(ShiftType.AFTERNOON, ShiftResolver.withoutVacation(ShiftType.MORNING, "P"))
    }

    @Test
    fun unknownCodesAreNotSilentlyConvertedToDaysOff() {
        assertEquals(ShiftType.UNKNOWN, ShiftResolver.fromCode("X"))
        assertEquals(ShiftType.UNKNOWN, ShiftResolver.fromCode(null))
    }

    @Test
    fun personalShiftCanBeResolvedWhenFactoryDataIsUnknown() {
        assertEquals(ShiftType.MORNING, ShiftResolver.withoutVacation(ShiftType.UNKNOWN, "R"))
    }
}

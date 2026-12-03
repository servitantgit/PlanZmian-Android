package com.grafik.notify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class ShiftReminderLogicTest {

    @Test
    fun reminderWindowIncludesThirtyMinutesAfterLeadTime() {
        val shiftStart = LocalDateTime.of(2026, 12, 4, 6, 0)
        val reminderAt = shiftStart.minusHours(2)

        assertFalse(ShiftReminderLogic.isWithinWindow(reminderAt.minusMinutes(1), shiftStart, 2))
        assertTrue(ShiftReminderLogic.isWithinWindow(reminderAt, shiftStart, 2))
        assertTrue(ShiftReminderLogic.isWithinWindow(reminderAt.plusMinutes(29), shiftStart, 2))
        assertFalse(ShiftReminderLogic.isWithinWindow(reminderAt.plusMinutes(30), shiftStart, 2))
    }

    @Test
    fun disabledLeadTimeNeverSchedulesReminder() {
        val shiftStart = LocalDateTime.of(2026, 12, 4, 6, 0)
        assertFalse(ShiftReminderLogic.isWithinWindow(shiftStart.minusMinutes(1), shiftStart, 0))
    }

    @Test
    fun notificationPostingRequiresAppNotificationsToBeEnabledOnAllAndroidVersions() {
        assertFalse(ShiftReminderLogic.canPostNotifications(32, true, false))
        assertTrue(ShiftReminderLogic.canPostNotifications(32, false, true))
        assertTrue(ShiftReminderLogic.canPostNotifications(32, true, true))
    }

    @Test
    fun notificationPostingRequiresRuntimePermissionOnAndroid13AndNewer() {
        assertFalse(ShiftReminderLogic.canPostNotifications(33, false, true))
        assertTrue(ShiftReminderLogic.canPostNotifications(33, true, true))
        assertFalse(ShiftReminderLogic.canPostNotifications(37, true, false))
    }

    @Test
    fun notificationKeyIsSpecificToDateBrigadeAndLeadTime() {
        val date = LocalDate.of(2026, 12, 4)
        assertEquals("sent_2026-12-04_A_2_6", ShiftReminderLogic.notificationKey(date, "A", 2, 6))
        assertEquals("sent_2026-12-04_A_2_14", ShiftReminderLogic.notificationKey(date, "A", 2, 14))
        assertFalse(
            ShiftReminderLogic.notificationKey(date, "A", 2, 6) ==
                ShiftReminderLogic.notificationKey(date, "A", 2, 14),
        )
    }
}

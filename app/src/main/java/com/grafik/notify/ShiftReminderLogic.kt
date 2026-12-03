package com.grafik.notify

import java.time.LocalDate
import java.time.LocalDateTime

object ShiftReminderLogic {

    const val WINDOW_MINUTES = 30L

    fun canPostNotifications(sdkInt: Int, runtimePermissionGranted: Boolean, appNotificationsEnabled: Boolean): Boolean =
        (sdkInt < 33 || runtimePermissionGranted) && appNotificationsEnabled

    fun isWithinWindow(
        now: LocalDateTime,
        shiftStart: LocalDateTime,
        leadHours: Int,
    ): Boolean {
        if (leadHours <= 0) return false
        val reminderAt = shiftStart.minusHours(leadHours.toLong())
        return !now.isBefore(reminderAt) && now.isBefore(reminderAt.plusMinutes(WINDOW_MINUTES))
    }

    fun notificationKey(date: LocalDate, brigadeId: String, leadHours: Int, shiftStartHour: Int): String =
        "sent_${date}_${brigadeId}_${leadHours}_${shiftStartHour}"
}

package com.grafik.notify

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.grafik.MainActivity
import com.grafik.data.PersonalRepository
import com.grafik.domain.ScheduleEngine
import com.grafik.domain.ShiftHours
import com.grafik.domain.ShiftType
import com.grafik.util.I18n
import com.grafik.widget.WidgetUpdateHelper
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

object ShiftNotifier {

    private const val CHANNEL_PREFIX = "shift_reminders"
    private const val WORK_NAME = "shift_reminder_periodic"

    private fun soundUri(sound: String): Uri? = when {
        sound == "silent" -> null
        sound == "default" -> Settings.System.DEFAULT_NOTIFICATION_URI
        sound == "alarm" -> Settings.System.DEFAULT_ALARM_ALERT_URI
        sound == "ringtone" -> Settings.System.DEFAULT_RINGTONE_URI
        sound.startsWith("content://") || sound.startsWith("android.resource://") || sound.startsWith("file://") ->
            Uri.parse(sound)
        else -> Settings.System.DEFAULT_NOTIFICATION_URI
    }

    private fun channelId(sound: String, vibrate: Boolean): String =
        CHANNEL_PREFIX + "_" + (sound + "|" + vibrate).hashCode().toUInt().toString(16)

    fun ensureChannel(context: Context, sound: String = "default", vibrate: Boolean = true, language: String = "en") {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val mgr = context.getSystemService(NotificationManager::class.java) ?: return
        val uri = soundUri(sound)
        val ch = NotificationChannel(
            channelId(sound, vibrate),
            I18n.t(language, "notificationChannelName"),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = I18n.t(language, "notificationChannelDescription")
            setSound(uri, null)
            if (vibrate) {
                enableVibration(true)
                setVibrationPattern(longArrayOf(0, 400, 200, 400))
            } else {
                enableVibration(false)
            }
        }
        mgr.createNotificationChannel(ch)
    }

    fun schedulePeriodic(context: Context) {
        val req = PeriodicWorkRequestBuilder<ShiftReminderWorker>(15, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            req,
        )
    }

    fun hasRuntimePermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED

    fun areAppNotificationsEnabled(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun canPostNotifications(context: Context): Boolean =
        ShiftReminderLogic.canPostNotifications(
            sdkInt = Build.VERSION.SDK_INT,
            runtimePermissionGranted = hasRuntimePermission(context),
            appNotificationsEnabled = areAppNotificationsEnabled(context),
        )

    @SuppressLint("MissingPermission")
    fun show(
        context: Context,
        title: String,
        body: String,
        id: Int = 1001,
        sound: String = "default",
        vibrate: Boolean = true,
        language: String = "en",
    ) {
        if (!canPostNotifications(context)) return
        ensureChannel(context, sound, vibrate, language)
        val intent = Intent(context, MainActivity::class.java)
        val pi = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(context, channelId(sound, vibrate))
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        val uri = soundUri(sound)
        if (uri != null) builder.setSound(uri) else builder.setSilent(true)
        if (vibrate) builder.setVibrate(longArrayOf(0, 400, 200, 400))
        NotificationManagerCompat.from(context).notify(id, builder.build())
    }
}

/**
 * Checks every ~15 min whether a shift starts within notifyLeadHours.
 */
class ShiftReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repo = PersonalRepository(applicationContext)
        val data = repo.personalData.first()
        val language = repo.language.first()

        // Always refresh widgets regardless of whether notifications are enabled.
        val notificationsOn = data.notificationsEnabled && data.notifyLeadHours > 0
        if (notificationsOn) {
            val brigade = com.grafik.domain.Brigade.fromId(data.myBrigadeId)
            val now = LocalDateTime.now()
            val today = LocalDate.now()
            val reminderPrefs = applicationContext.getSharedPreferences(
                "shift_reminder_state",
                Context.MODE_PRIVATE,
            )

            // Check today and tomorrow; deduplicate each shift reminder.
            for (offset in 0..1) {
                val date = today.plusDays(offset.toLong())
                val info = ScheduleEngine.dayInfo(
                    data, date.year, date.monthValue, date.dayOfMonth, brigade
                )
                if (!info.effectiveShift.isWorking) continue
                val startH = ShiftHours.startHour(info.effectiveShift) ?: continue
                val start = LocalDateTime.of(date, LocalTime.of(startH, 0))
                val notificationKey = ShiftReminderLogic.notificationKey(date, brigade.id, data.notifyLeadHours, startH)
                if (
                    ShiftReminderLogic.isWithinWindow(now, start, data.notifyLeadHours) &&
                    !reminderPrefs.getBoolean(notificationKey, false) &&
                    ShiftNotifier.canPostNotifications(applicationContext)
                ) {
                    val labelKey = when (info.effectiveShift) {
                        ShiftType.MORNING -> "notificationMorning"
                        ShiftType.AFTERNOON -> "notificationAfternoon"
                        ShiftType.NIGHT -> "notificationNight"
                        else -> null
                    }
                    val label = labelKey?.let { I18n.t(language, it) } ?: info.effectiveShift.code
                    val title = "${I18n.t(language, "notificationShiftIn")} ${data.notifyLeadHours}${I18n.t(language, "hourShort")}"
                    val body = "${I18n.t(language, "brigade")} ${brigade.id}: $label · ${I18n.t(language, "notificationAt")} ${startH}:00"
                    ShiftNotifier.show(
                        applicationContext,
                        title = title,
                        body = body,
                        id = 2000 + offset,
                        sound = data.notificationSound,
                        vibrate = data.notificationVibration,
                        language = language,
                    )
                    reminderPrefs.edit().putBoolean(notificationKey, true).apply()
                }
            }
        }

        WidgetUpdateHelper.updateAllWidgets(applicationContext)
        return Result.success()
    }
}

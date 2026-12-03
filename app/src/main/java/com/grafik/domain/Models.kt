package com.grafik.domain

/** Shift codes matching the web app: R morning, P afternoon, N night, empty = day off. */
enum class ShiftType(val code: String, val emoji: String) {
    FREE("", "🏖️"),
    MORNING("R", "🌅"),
    AFTERNOON("P", "🌤️"),
    NIGHT("N", "🌙"),
    VACATION("U", "🌴"),
    UNKNOWN("?", "❔");

    companion object {
        fun fromCode(code: String?): ShiftType = when (code?.uppercase()) {
            "R" -> MORNING
            "P" -> AFTERNOON
            "N" -> NIGHT
            "U" -> VACATION
            else -> UNKNOWN
        }
    }

    val isWorking: Boolean
        get() = this == MORNING || this == AFTERNOON || this == NIGHT
}

enum class Brigade(val id: String, val colorHex: Long) {
    A("A", 0xFFE74C3CL), // Red
    B("B", 0xFF27AE60L), // Green
    C("C", 0xFF2980B9L), // Blue
    D("D", 0xFF8E44ADL); // Purple

    companion object {
        fun fromId(id: String): Brigade =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: A
    }
}

/** Country used to compute public holidays shown in the calendar. */
enum class Country(val id: String, val flag: String, val labelKey: String) {
    PL("PL", "🇵🇱", "countryPl"),
    UA("UA", "🇺🇦", "countryUa");

    companion object {
        fun fromId(id: String): Country =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: UA
    }
}

/** A public holiday. [key] is a stable i18n key translated in [com.grafik.util.I18n]. */
data class Holiday(
    val key: String,
    val emoji: String = "🎉",
)

data class OvertimeEntry(
    val beforeHours: Double? = null,
    val afterHours: Double? = null,
    /** Hours worked on a factory-free day without adding a full shift. */
    val weekendHours: Double? = null,
) {
    val hasAny: Boolean
        get() = (beforeHours ?: 0.0) > 0 ||
            (afterHours ?: 0.0) > 0 ||
            (weekendHours ?: 0.0) > 0
}

data class PersonalData(
    val vacations: Map<String, List<String>> = emptyMap(),
    val notes: Map<String, String> = emptyMap(),
    val overtimes: Map<String, OvertimeEntry> = emptyMap(),
    val customShifts: Map<String, String> = emptyMap(),
    val vacationLimits: Map<String, Int> = mapOf(
        "A" to 26, "B" to 26, "C" to 26, "D" to 26
    ),
    /** Vacation days already used before tracking began, per brigade. */
    val vacationPreUsed: Map<String, Int> = emptyMap(),
    /** Hours before shift start to notify (0 = off) */
    val notifyLeadHours: Int = 1,
    val notificationsEnabled: Boolean = true,
    /** Notification sound: "default", "silent", or a content:// uri of a device tone */
    val notificationSound: String = "default",
    /** Vibrate when the reminder fires */
    val notificationVibration: Boolean = true,
    val myBrigadeId: String = "A",
    val cellSkin: String = "FULL_FILL", // FULL_FILL, CALM_STRIP, COLORED_OUTLINE
    /** Opacity (0..1) of the FULL_FILL cell background. 1 = fully opaque, 0 = invisible. */
    val cellOpacity: Float = 1f,
    val privacyMode: Boolean = false,
    val customColors: Map<String, Long> = emptyMap(), // ShiftType.code -> Color hex
    /** Country id ("PL"/"UA") used to compute public holidays. */
    val country: String = "UA"
)

fun dayKey(year: Int, month: Int, day: Int): String = "$year-$month-$day"
fun otKey(year: Int, month: Int, day: Int, brigade: String): String =
    "$year-$month-$day-$brigade"

data class DayInfo(
    val year: Int,
    val month: Int,
    val day: Int,
    val brigade: Brigade,
    val factoryShift: ShiftType,
    val effectiveShift: ShiftType,
    val isVacation: Boolean,
    val note: String?,
    val overtime: OvertimeEntry?,
    val holiday: Holiday? = null,
)

enum class AppView { DASHBOARD, MONTH, TABLE, FAQ, SETTINGS }

/** Typical shift start hours (local) — used for notifications. */
object ShiftHours {
    fun startHour(shift: ShiftType): Int? = when (shift) {
        ShiftType.MORNING -> 6
        ShiftType.AFTERNOON -> 14
        ShiftType.NIGHT -> 22
        else -> null
    }
}

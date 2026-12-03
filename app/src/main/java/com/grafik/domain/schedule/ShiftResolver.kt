package com.grafik.domain.schedule

import com.grafik.domain.ShiftType

/**
 * Resolves the factory schedule and one personal day override.
 *
 * A null override means "use factory"; an empty string is an explicit day off.
 * Vacation is an overlay and does not erase the underlying scheduled shift.
 */
object ShiftResolver {

    fun fromCode(code: String?): ShiftType = when (code?.uppercase()) {
        null -> ShiftType.UNKNOWN
        "", "W" -> ShiftType.FREE
        "R" -> ShiftType.MORNING
        "P" -> ShiftType.AFTERNOON
        "N" -> ShiftType.NIGHT
        "U" -> ShiftType.VACATION
        else -> ShiftType.UNKNOWN
    }

    fun withoutVacation(factory: ShiftType, personalOverride: String?): ShiftType =
        personalOverride?.let(::fromCode) ?: factory

    fun effective(
        factory: ShiftType,
        personalOverride: String?,
        isVacation: Boolean,
    ): ShiftType = if (isVacation) {
        ShiftType.VACATION
    } else {
        withoutVacation(factory, personalOverride)
    }
}

package com.grafik.domain

import java.time.LocalDate

/**
 * Computes public holidays for a given country and date.
 * Only PL (Poland) and UA (Ukraine) are supported for now.
 * Movable holidays (Easter, Pentecost, Corpus Christi) are computed per year.
 */
object Holidays {

    fun get(year: Int, month: Int, day: Int, country: String): Holiday? {
        if (year < 2000 || year > 2150) return null
        return when (Country.fromId(country)) {
            Country.PL -> polishHoliday(year, month, day)
            Country.UA -> ukrainianHoliday(year, month, day)
        }
    }

    fun isHoliday(year: Int, month: Int, day: Int, country: String): Boolean =
        get(year, month, day, country) != null

    // ---- Poland (Gregorian Easter) ----
    private fun polishHoliday(year: Int, month: Int, day: Int): Holiday? {
        if (year < 2000 || year > 2150) return null
        val date = LocalDate.of(year, month, day)
        val easter = gregorianEaster(year)
        return when {
            month == 1 && day == 1 -> Holiday("holidayNewYear", "🎉")
            month == 1 && day == 6 -> Holiday("holidayEpiphany", "👑")
            month == 5 && day == 1 -> Holiday("holidayLabourDay", "⚒️")
            month == 5 && day == 3 -> Holiday("holidayConstitutionDay", "🇵🇱")
            month == 8 && day == 15 -> Holiday("holidayAssumption", "🕊️")
            month == 11 && day == 1 -> Holiday("holidayAllSaints", "🕯️")
            month == 11 && day == 11 -> Holiday("holidayIndependenceDay", "🇵🇱")
            month == 12 && day == 25 -> Holiday("holidayChristmas", "🎄")
            month == 12 && day == 26 -> Holiday("holidaySecondChristmas", "🎄")
            date == easter -> Holiday("holidayEasterSunday", "🐣")
            date == easter.plusDays(1) -> Holiday("holidayEasterMonday", "🐣")
            date == easter.plusDays(49) -> Holiday("holidayPentecost", "🕊️")
            date == easter.plusDays(60) -> Holiday("holidayCorpusChristi", "⛪")
            else -> null
        }
    }

    // ---- Ukraine (Orthodox Easter) ----
    private fun ukrainianHoliday(year: Int, month: Int, day: Int): Holiday? {
        if (year < 2000 || year > 2150) return null
        val date = LocalDate.of(year, month, day)
        val easter = orthodoxEaster(year)
        return when {
            month == 1 && day == 1 -> Holiday("holidayNewYear", "🎉")
            month == 1 && day == 7 -> Holiday("holidayOrthodoxChristmas", "🎄")
            month == 3 && day == 8 -> Holiday("holidayWomensDay", "🌸")
            month == 5 && day == 1 -> Holiday("holidayLabourDay", "⚒️")
            month == 5 && day == 9 -> Holiday("holidayVictoryDay", "🕊️")
            month == 6 && day == 28 -> Holiday("holidayConstitutionDay", "🇺🇦")
            month == 8 && day == 24 -> Holiday("holidayIndependenceDay", "🇺🇦")
            month == 10 && day == 14 -> Holiday("holidayDefendersDay", "🛡️")
            month == 12 && day == 25 -> Holiday("holidayChristmas", "🎄")
            date == easter -> Holiday("holidayEasterSunday", "🐣")
            date == easter.plusDays(1) -> Holiday("holidayEasterMonday", "🐣")
            date == easter.plusDays(49) -> Holiday("holidayPentecost", "🕊️")
            else -> null
        }
    }

    /** Gregorian (Western) Easter using the Meeus/Jones/Butcher algorithm. */
    fun gregorianEaster(year: Int): LocalDate {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = ((h + l - 7 * m + 114) % 31) + 1
        return LocalDate.of(year, month, day)
    }

    /** Julian (Orthodox) Easter converted to the Gregorian calendar. */
    fun orthodoxEaster(year: Int): LocalDate {
        val a = year % 4
        val b = year % 7
        val c = year % 19
        val d = (19 * c + 15) % 30
        val e = (2 * a + 4 * b - d + 34) % 7
        val month = (d + e + 114) / 31
        val day = ((d + e + 114) % 31) + 1
        val julian = LocalDate.of(year, month, day)
        val offset = year / 100 - year / 400 - 2
        return julian.plusDays(offset.toLong())
    }
}

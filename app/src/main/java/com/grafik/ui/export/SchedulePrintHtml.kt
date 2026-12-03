package com.grafik.ui.export

import com.grafik.domain.AppView
import com.grafik.domain.ScheduleEngine
import com.grafik.domain.dayKey
import com.grafik.ui.UiState
import com.grafik.util.I18n
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Creates a self-contained HTML document for Android's system print service. */
object SchedulePrintHtml {

    fun build(state: UiState, today: LocalDate = LocalDate.now()): String {
        val lang = state.language
        val title = when (state.view) {
            AppView.DASHBOARD -> I18n.t(lang, "dashboard")
            AppView.MONTH -> I18n.t(lang, "month")
            AppView.TABLE -> I18n.t(lang, "table")
            else -> I18n.t(lang, "appName")
        }
        val html = StringBuilder()
        html.append(
            """
            <!doctype html>
            <html lang="${escape(lang)}">
            <head>
              <meta charset="UTF-8">
              <meta name="viewport" content="width=device-width, initial-scale=1">
              <title>PlanZmian</title>
              <style>
                @page { size: A4; margin: 12mm; }
                body { font-family: Arial, sans-serif; color: #111; font-size: 10pt; }
                h1 { font-size: 18pt; margin: 0 0 4mm; }
                h2 { font-size: 13pt; margin: 8mm 0 3mm; page-break-after: avoid; }
                p { margin: 0 0 5mm; color: #444; }
                table { width: 100%; border-collapse: collapse; margin-bottom: 5mm; }
                thead { display: table-header-group; }
                tr { page-break-inside: avoid; }
                th, td { border: 1px solid #bbb; padding: 5px 6px; text-align: left; vertical-align: top; }
                th { background: #eee; font-weight: 700; }
                td.date { white-space: nowrap; }
                td.shift { font-weight: 700; text-align: center; width: 12%; }
                .muted { color: #666; }
              </style>
            </head>
            <body>
            """.trimIndent(),
        )
        html.append("<h1>PlanZmian · ${escape(title)}</h1>")
        html.append("<p>${escape(I18n.t(lang, "brigade"))} ${escape(state.brigade.id)} · ${state.year}</p>")

        when {
            state.view == AppView.DASHBOARD -> {
                val start = today.with(DayOfWeek.MONDAY)
                html.append("<h2>${escape(I18n.t(lang, "dashboard"))} · ${start.format(DATE_FORMAT)} – ${start.plusDays(6).format(DATE_FORMAT)}</h2>")
                appendRows(html, state, (0L..6L).map(start::plusDays))
            }
            state.isYearMode && (state.view == AppView.MONTH || state.view == AppView.TABLE) -> {
                for (month in 1..12) {
                    html.append("<h2>${state.year}-${month.toString().padStart(2, '0')}</h2>")
                    appendRows(
                        html,
                        state,
                        (1..YearMonth.of(state.year, month).lengthOfMonth()).map { day ->
                            LocalDate.of(state.year, month, day)
                        },
                    )
                }
            }
            else -> {
                html.append("<h2>${state.year}-${state.month.toString().padStart(2, '0')}</h2>")
                appendRows(
                    html,
                    state,
                    (1..ScheduleEngine.daysInMonth(state.year, state.month)).map { day ->
                        LocalDate.of(state.year, state.month, day)
                    },
                )
            }
        }

        html.append("</body></html>")
        return html.toString()
    }

    private fun appendRows(html: StringBuilder, state: UiState, dates: List<LocalDate>) {
        val lang = state.language
        val privacy = state.personal.privacyMode
        html.append("<table><thead><tr>")
        html.append("<th>${escape(I18n.t(lang, "date"))}</th>")
        html.append("<th>${escape(I18n.t(lang, "shift"))}</th>")
        html.append("<th>${escape(I18n.t(lang, "holiday"))} / ${escape(I18n.t(lang, "vacation"))}</th>")
        if (!privacy) {
            html.append("<th>${escape(I18n.t(lang, "overtime"))}</th>")
            html.append("<th>${escape(I18n.t(lang, "note"))}</th>")
        }
        html.append("</tr></thead><tbody>")

        dates.forEach { date ->
            val info = ScheduleEngine.dayInfo(
                state.personal,
                date.year,
                date.monthValue,
                date.dayOfMonth,
                state.brigade,
            )
            val shift = if (info.isVacation) {
                "${info.effectiveShift.code} · ${I18n.t(lang, "vacation")}"
            } else {
                info.effectiveShift.code.ifEmpty { "—" }
            }
            val holiday = info.holiday?.let { I18n.t(lang, it.labelKey) + " " + it.emoji }.orEmpty()
            val overtime = if (privacy) "" else {
                val breakdown = ScheduleEngine.overtimeBreakdown(
                    state.personal,
                    date.year,
                    date.monthValue,
                    date.dayOfMonth,
                    state.brigade,
                )
                buildList {
                    if (breakdown.h50 > 0.0) add("+50% ${formatHours(breakdown.h50)}h")
                    if (breakdown.h100 > 0.0) add("+100% ${formatHours(breakdown.h100)}h")
                    if (breakdown.h200 > 0.0) add("+200% ${formatHours(breakdown.h200)}h")
                }.joinToString(" · ")
            }
            val note = if (privacy) "" else state.personal.notes[dayKey(date.year, date.monthValue, date.dayOfMonth)].orEmpty()

            html.append("<tr>")
            html.append("<td class=\"date\">${date.format(DATE_FORMAT)}</td>")
            html.append("<td class=\"shift\">${escape(shift)}</td>")
            html.append("<td>${escape(holiday)}</td>")
            if (!privacy) {
                html.append("<td>${escape(overtime)}</td>")
                html.append("<td>${escape(note)}</td>")
            }
            html.append("</tr>")
        }

        html.append("</tbody></table>")
    }

    private fun formatHours(value: Double): String =
        String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')

    private fun escape(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")

    private val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")
}

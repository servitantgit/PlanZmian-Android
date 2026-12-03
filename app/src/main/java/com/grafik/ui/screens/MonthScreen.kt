package com.grafik.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grafik.domain.DayInfo
import com.grafik.domain.ScheduleEngine
import com.grafik.domain.ShiftHours
import com.grafik.domain.ShiftType
import com.grafik.domain.overtime.OvertimeBreakdown
import com.grafik.ui.GrafikViewModel
import com.grafik.ui.theme.shiftContentColor
import com.grafik.ui.UiState
import com.grafik.ui.components.ShiftHandoffFlowCard
import com.grafik.util.I18n
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun MonthScreen(state: UiState, vm: GrafikViewModel) {
    val lang = state.language

    if (state.isYearMode) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            item {
                Text(
                    text = "${state.year}",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
                if (!state.isScheduleAvailable) {
                    Text(
                        text = I18n.t(lang, "noSchedule"),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
            }
            items((1..12).toList()) { m ->
                MonthCalendarBlock(state, m, vm)
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
        ) {
            MonthHeader(state, vm)
            if (!state.isScheduleAvailable) {
                Text(
                    text = I18n.t(lang, "noSchedule"),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            }
            MonthCalendarBlock(state, state.month, vm)

            if (state.isEditMode) {
                EditPalette(state, vm)
            }
            if (state.isOvertimeEditMode) {
                EditOvertimePalette(state, vm)
            }

            val selected = state.selectedDay?.let { d -> state.getMonthDays(state.month).firstOrNull { it.day == d } }

            // Shift handoff flow for the selected day (or today if it is in this month).
            val handoffRef = selected ?: run {
                val today = LocalDate.now()
                if (today.year == state.year && today.monthValue == state.month)
                    ScheduleEngine.dayInfo(state.personal, today.year, today.monthValue, today.dayOfMonth, state.brigade)
                else
                    state.getMonthDays(state.month).firstOrNull()
            }
            if (handoffRef != null && state.isScheduleAvailable) {
                ShiftHandoffFlowCard(
                    state = state,
                    cells = state.handoffFor(handoffRef.year, handoffRef.month, handoffRef.day),
                )
            }

            if (selected != null) {
                DayDetailPanel(
                    info = selected,
                    lang = lang,
                    overtime = ScheduleEngine.overtimeBreakdown(state.personal, selected.year, selected.month, selected.day, state.brigade),
                    onNoteChanged = { vm.onNoteChanged(selected.day, it) },
                )
            }
        }
    }
}

@Composable
private fun MonthHeader(state: UiState, vm: GrafikViewModel) {
    val lang = state.language
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { vm.prevMonth() }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Prev")
        }
        Text(
            text = "${I18n.monthName(lang, state.month)} ${state.year}",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
        )
        IconButton(onClick = { vm.nextMonth() }) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next")
        }
    }
}

@Composable
private fun MonthCalendarBlock(state: UiState, month: Int, vm: GrafikViewModel) {
    val lang = state.language
    val ym = YearMonth.of(state.year, month)
    val firstDow = ym.atDay(1).dayOfWeek
    val offset = (firstDow.value - DayOfWeek.MONDAY.value + 7) % 7
    val days = state.getMonthDays(month)

    Column {
        if (state.isYearMode) {
            Text(
                text = I18n.monthName(lang, month).replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        // Stats summary
        if (state.isScheduleAvailable && (!state.isYearMode || month == 1)) {
            Text(
                text = "${I18n.t(lang, "vacUsed")}: ${state.vacationUsedTotal}/${state.vacationLimit} " +
                    "(${I18n.t(lang, "workingDays")}) · ${I18n.t(lang, "vacLeft")}: ${state.vacationLeft}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                modifier = Modifier.padding(vertical = 4.dp),
            )
        }

        val headers = listOf(
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY
        )
        Row(Modifier.fillMaxWidth()) {
            headers.forEach { dow ->
                val isWeekend = dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY
                Text(
                    text = I18n.dayOfWeek(lang, dow),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isWeekend) Color(0xFFE74C3CL) else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                    fontWeight = if (isWeekend) FontWeight.Bold else FontWeight.Normal
                )
            }
        }

        val cells = buildList {
            repeat(offset) { add(null as DayInfo?) }
            addAll(days)
            while (size % 7 != 0) add(null)
        }

        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { info ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .padding(2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (info != null) {
                            DayCell(
                                state = state,
                                info = info,
                                selected = !state.isYearMode && state.selectedDay == info.day && state.month == month,
                                onClick = {
                                if (!state.isYearMode) {
                                    when {
                                        state.isEditMode -> vm.paintDay(info.day)
                                        state.isOvertimeEditMode -> vm.selectDayForOvertime(info.day)
                                        else -> vm.selectDay(info.day)
                                    }
                                }
                            },
                            )
                        }
                    }
                }
            }
        }

        // Legend
        if (!state.isYearMode) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.Center) {
                listOf("R", "P", "N", "U").forEach { code ->
                    val type = ShiftType.fromCode(code)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
                        Box(Modifier.size(10.dp).background(state.shiftColor(type), CircleShape))
                        Spacer(Modifier.size(4.dp))
                        val start = ShiftHours.startHour(type)
                        val label = if (start != null) "${I18n.shiftCode(code)} ($start-${(start+8)%24})" else I18n.shiftCode(code)
                        Text(text = label, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(state: UiState, info: DayInfo, selected: Boolean, onClick: () -> Unit) {
    val displayedShift = info.effectiveShift
    val baseColor = state.shiftColor(displayedShift)

    val isToday = run {
        val t = LocalDate.now()
        info.year == t.year && info.month == t.monthValue && info.day == t.dayOfMonth
    }

    val todayColor = Color(0xFFF39C12L) // Gold/Orange for highlighting today

    val skin = state.personal.cellSkin

    val opacity = state.personal.cellOpacity
    val background = when(skin) {
        "FULL_FILL" -> baseColor.copy(alpha = opacity)
        "CALM_STRIP" -> Color.Transparent
        "COLORED_OUTLINE" -> Color.Transparent
        else -> baseColor.copy(alpha = opacity)
    }
    val textColor = if (skin == "FULL_FILL") {
        shiftContentColor(background.compositeOver(MaterialTheme.colorScheme.background))
    } else {
        baseColor
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .then(
                if (selected) Modifier.border(2.dp, baseColor, RoundedCornerShape(8.dp))
                else if (isToday) Modifier.border(2.dp, todayColor, RoundedCornerShape(8.dp))
                else if (skin == "COLORED_OUTLINE") Modifier.border(1.dp, baseColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        if (skin == "CALM_STRIP") {
            Box(Modifier.align(Alignment.CenterStart).fillMaxHeight().width(4.dp).background(baseColor))
        }

        if (info.holiday != null) {
            Text(
                text = info.holiday.emoji,
                fontSize = 8.sp,
                modifier = Modifier.align(Alignment.TopStart).padding(2.dp),
            )
        }

        val overtime = ScheduleEngine.overtimeBreakdown(
            state.personal, info.year, info.month, info.day, info.brigade
        )
        if (overtime.totalHours > 0.0) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(5.dp)
                    .background(state.overtimeRateColor(overtime.highestRate), CircleShape)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = info.day.toString(),
                fontSize = 12.sp,
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
            )

            Text(
                text = I18n.shiftCode(displayedShift.code),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
            )
        }
    }
}

@Composable
private fun DayDetailPanel(
    info: DayInfo,
    lang: String,
    overtime: OvertimeBreakdown,
    onNoteChanged: (String) -> Unit,
) {
    var noteText by remember(info.day, info.month, info.year, info.note) {
        mutableStateOf(info.note.orEmpty())
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "${info.day}.${info.month}.${info.year} · ${I18n.shiftLabel(lang, info.effectiveShift.code)}",
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
        )
        if (info.holiday != null) {
            Text(
                text = "${info.holiday.emoji} ${I18n.t(lang, info.holiday.key)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (info.isVacation) {
            Text(
                text = "${ShiftType.VACATION.emoji} ${I18n.t(lang, "vacation")}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (overtime.totalHours > 0.0) {
            val entry = info.overtime
            val detail = buildList {
                if ((entry?.beforeHours ?: 0.0) > 0) add("${I18n.t(lang, "before")} ${formatHours(entry!!.beforeHours!!)} h")
                if ((entry?.afterHours ?: 0.0) > 0) add("${I18n.t(lang, "after")} ${formatHours(entry!!.afterHours!!)} h")
                if ((entry?.weekendHours ?: 0.0) > 0) add("${I18n.t(lang, "weekendHours")} ${formatHours(entry!!.weekendHours!!)} h")
            }.joinToString(" · ")
            val rates = buildList {
                if (overtime.h50 > 0.0) add("+50% ${formatHours(overtime.h50)} h")
                if (overtime.h100 > 0.0) add("+100% ${formatHours(overtime.h100)} h")
                if (overtime.h200 > 0.0) add("+200% ${formatHours(overtime.h200)} h")
            }.joinToString(" · ")
            Text(
                text = "${I18n.t(lang, "overtime")}: ${formatHours(overtime.totalHours)} h" +
                    (if (detail.isNotEmpty()) " ($detail)" else "") +
                    (if (rates.isNotEmpty()) " · $rates" else ""),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
            )
        }

        // Notes (enabled in all modes)
        OutlinedTextField(
            value = noteText,
            onValueChange = { noteText = it; onNoteChanged(it) },
            label = { Text(I18n.t(lang, "note") + " · " + I18n.t(lang, "autoSave")) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = false,
            maxLines = 3,
        )
    }
}

@Composable
private fun EditPalette(state: UiState, vm: GrafikViewModel) {
    val lang = state.language
    val brush = state.editBrush
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = I18n.t(lang, "editShifts"),
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = I18n.t(lang, "paintHint"),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf("R", "P", "N").forEach { code ->
                val type = ShiftType.fromCode(code)
                ShiftColorChip(
                    selected = brush == code,
                    onClick = { vm.setEditBrush(code) },
                    label = "${I18n.shiftCode(code)} · ${I18n.shiftLabel(lang, code)}",
                    color = state.shiftColor(type),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ShiftColorChip(
                selected = brush == "",
                onClick = { vm.setEditBrush("") },
                label = I18n.t(lang, "dayOff"),
                color = state.shiftColor(ShiftType.FREE),
            )
            ShiftColorChip(
                selected = brush == "U",
                onClick = { vm.setEditBrush("U") },
                label = I18n.t(lang, "vacation"),
                color = state.shiftColor(ShiftType.VACATION),
            )
            ShiftColorChip(
                selected = brush == "RESET",
                onClick = { vm.setEditBrush("RESET") },
                label = I18n.t(lang, "resetToFactory"),
                color = Color(0xFF95A5A6L),
            )
        }

        Button(
            onClick = { vm.finishEditMode() },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Default.Done, null)
            Spacer(Modifier.width(6.dp))
            Text(I18n.t(lang, "finishEditing"))
        }
    }
}

@Composable
private fun ShiftColorChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val onColor = if (color.luminance() > 0.5f) Color(0xFF212121L) else Color.White
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        modifier = modifier,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = color.copy(alpha = if (selected) 1f else 0.2f),
            labelColor = if (selected) onColor else color,
            selectedContainerColor = color,
            selectedLabelColor = onColor,
        ),
    )
}

@Composable
private fun EditOvertimePalette(state: UiState, vm: GrafikViewModel) {
    val lang = state.language
    val selectedDay = state.selectedDay
    val selectedInfo = selectedDay?.let { day ->
        ScheduleEngine.dayInfo(state.personal, state.year, state.month, day, state.brigade)
    }
    val factoryFree = selectedInfo?.factoryShift == ShiftType.FREE
    val scheduledWorking = selectedInfo?.let {
        ScheduleEngine.scheduledShift(state.personal, it.year, it.month, it.day, it.brigade).isWorking
    } == true
    val canEditBeforeAfter = scheduledWorking
    val canEditWeekend = factoryFree && !scheduledWorking

    var beforeText by remember(selectedDay) {
        mutableStateOf(state.otDefaultBefore?.let { formatHours(it) }.orEmpty())
    }
    var afterText by remember(selectedDay) {
        mutableStateOf(state.otDefaultAfter?.let { formatHours(it) }.orEmpty())
    }
    var weekendText by remember(selectedDay) {
        mutableStateOf(state.otDefaultWeekend?.let { formatHours(it) }.orEmpty())
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = I18n.t(lang, "editOvertime"),
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
        )
        if (selectedDay != null) {
            Text(
                text = "$selectedDay.${state.month}.${state.year}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Text(
            text = I18n.t(lang, "overtimeEditHint"),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
        )

        when {
            selectedDay == null -> Text(I18n.t(lang, "editHint"))
            canEditWeekend -> {
                OutlinedTextField(
                    value = weekendText,
                    onValueChange = {
                        weekendText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }
                        vm.setOtDefaultWeekend(parseHours(weekendText))
                    },
                    label = { Text(I18n.t(lang, "weekendHours") + " h") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
            }
            canEditBeforeAfter -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = beforeText,
                        onValueChange = {
                            beforeText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }
                            vm.setOtDefaultBefore(parseHours(beforeText))
                        },
                        label = { Text(I18n.t(lang, "before") + " h") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                    OutlinedTextField(
                        value = afterText,
                        onValueChange = {
                            afterText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }
                            vm.setOtDefaultAfter(parseHours(afterText))
                        },
                        label = { Text(I18n.t(lang, "after") + " h") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                }
            }
            else -> Text(I18n.t(lang, "noSchedule"), color = MaterialTheme.colorScheme.error)
        }

        Button(
            onClick = { vm.finishOvertimeEditMode() },
            modifier = Modifier.fillMaxWidth(),
            enabled = selectedDay != null && (canEditWeekend || canEditBeforeAfter),
        ) {
            Icon(Icons.Default.Done, null)
            Spacer(Modifier.width(6.dp))
            Text(I18n.t(lang, "finishEditing"))
        }
    }
}

private fun parseHours(s: String): Double? {
    val t = s.trim().replace(',', '.')
    if (t.isEmpty()) return null
    return t.toDoubleOrNull()?.takeIf { it > 0.0 }
}

private fun formatHours(v: Double): String =
    if (v == v.toLong().toDouble()) v.toLong().toString() else v.toString()

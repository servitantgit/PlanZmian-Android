package com.grafik.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grafik.domain.Brigade
import com.grafik.domain.DayInfo
import com.grafik.domain.ScheduleEngine
import com.grafik.ui.GrafikViewModel
import com.grafik.ui.theme.shiftContentColor
import com.grafik.ui.UiState
import com.grafik.util.I18n
import java.time.LocalDate

@Composable
fun TableScreen(state: UiState) {
    val lang = state.language

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = if (state.isYearMode) "${state.year} — ${I18n.t(lang, "allBrigades")}" 
                   else "${I18n.monthName(lang, state.month)} ${state.year} — ${I18n.t(lang, "allBrigades")}",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 12.dp)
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

        val months = if (state.isYearMode) (1..12).toList() else listOf(state.month)

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(months) { m ->
                val horizontalScroll = rememberScrollState()
                val today = LocalDate.now()
                
                if (today.year == state.year && today.monthValue == m) {
                    LaunchedEffect(Unit) {
                        val cellWidth = 30 // dp
                        val scrollPos = (today.dayOfMonth - 1) * cellWidth
                        // Scroll to today (rough conversion from dp to px by *3)
                        horizontalScroll.scrollTo(scrollPos * 3)
                    }
                }

                Text(
                    text = I18n.monthName(lang, m).uppercase(), 
                    style = MaterialTheme.typography.labelSmall, 
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                    fontWeight = FontWeight.Bold
                )
                
                Row(modifier = Modifier.fillMaxWidth()) {
                    // Fixed Legend Column
                    Column {
                        Box(Modifier.width(60.dp).height(30.dp), contentAlignment = Alignment.Center) {
                            Text(I18n.t(lang, "brigade"), fontWeight = FontWeight.Bold, fontSize = 10.sp)
                        }
                        Brigade.entries.forEach { b ->
                            Box(
                                Modifier.width(60.dp).height(35.dp).background(Color(b.colorHex).copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(b.id, fontWeight = FontWeight.Bold, color = Color(b.colorHex))
                            }
                        }
                    }
                    
                    // Independent Scrollable Data Columns
                    Box(modifier = Modifier.horizontalScroll(horizontalScroll).weight(1f)) {
                        MonthDataGrid(state, m)
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthDataGrid(state: UiState, month: Int) {
    val daysInMonth = ScheduleEngine.daysInMonth(state.year, month)
    val today = LocalDate.now()
    val todayColor = Color(0xFFF39C12L)

    Column {
        // Header row (Days)
        Row {
            (1..daysInMonth).forEach { d ->
                val isToday = today.year == state.year && today.monthValue == month && today.dayOfMonth == d
                Box(
                    Modifier
                        .width(30.dp)
                        .height(30.dp)
                        .then(
                            if (isToday) Modifier.border(1.dp, todayColor, RoundedCornerShape(4.dp))
                            else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val date = LocalDate.of(state.year, month, d)
                        Text(
                            text = d.toString(),
                            fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Bold,
                            fontSize = 10.sp,
                            color = if (isToday) todayColor else Color.Unspecified
                        )
                        Text(
                            text = I18n.dayOfWeek(state.language, date.dayOfWeek).take(1),
                            fontSize = 8.sp,
                            color = if (isToday) todayColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }

        Brigade.entries.forEach { b ->
            Row {
                (1..daysInMonth).forEach { d ->
                    val info = ScheduleEngine.dayInfo(state.personal, state.year, month, d, b)
                    val isToday = today.year == state.year && today.monthValue == month && today.dayOfMonth == d
                    TableCell(state, info, isToday, todayColor)
                }
            }
        }
    }
}

@Composable
private fun TableCell(state: UiState, info: DayInfo, isToday: Boolean, todayColor: Color) {
    val displayedShift = info.effectiveShift
    val baseColor = state.shiftColor(displayedShift)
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
        Modifier
            .width(30.dp)
            .height(35.dp)
            .background(background)
            .then(
                if (isToday) Modifier.border(1.dp, todayColor)
                else if (skin == "COLORED_OUTLINE") Modifier.border(1.dp, baseColor.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                else Modifier
            )
            .padding(1.dp),
        contentAlignment = Alignment.Center
    ) {
        if (skin == "CALM_STRIP") {
            Box(Modifier.align(Alignment.CenterStart).fillMaxHeight().width(3.dp).background(baseColor))
        }
        
        Text(
            text = I18n.shiftCode(displayedShift.code),
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        
        if (info.isVacation && skin != "FULL_FILL") {
            Box(Modifier.align(Alignment.BottomEnd).size(4.dp).background(baseColor, CircleShape))
        }

        val overtime = ScheduleEngine.overtimeBreakdown(
            state.personal, info.year, info.month, info.day, info.brigade
        )
        if (overtime.totalHours > 0.0) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(1.dp)
                    .size(4.dp)
                    .background(state.overtimeRateColor(overtime.highestRate), CircleShape)
            )
        }
    }
}

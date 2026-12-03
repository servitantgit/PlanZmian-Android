package com.grafik.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grafik.domain.ScheduleEngine
import com.grafik.ui.UiState
import com.grafik.ui.components.ShiftHandoffFlowCard
import com.grafik.util.I18n
import java.time.LocalDate

@Composable
fun DashboardScreen(state: UiState) {
    val lang = state.language
    val isPrivacy = state.personal.privacyMode
    val today = state.today
    val todayScheduleAvailable = ScheduleEngine.isScheduleAvailable(LocalDate.now().year)
    val displayShift = if (isPrivacy) today.factoryShift else today.effectiveShift
    val untilFree = ScheduleEngine.daysUntilFree(state.personal, state.brigade)
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = I18n.t(lang, "todayShift"),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = displayShift.emoji,
                        fontSize = 48.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = when (displayShift) {
                            com.grafik.domain.ShiftType.FREE -> I18n.t(lang, "dayOff")
                            com.grafik.domain.ShiftType.UNKNOWN -> I18n.t(lang, "noSchedule")
                            else -> I18n.shiftLabel(lang, displayShift.code)
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = LocalDate.now().toString() + " · " +
                            I18n.t(lang, "brigade") + " " + state.brigade.id,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    )
                }

                IconButton(
                    onClick = {
                        val text = "${I18n.t(lang, "todayShift")}: ${I18n.shiftLabel(lang, displayShift.code)} (${I18n.shiftCode(displayShift.code)})"
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        context.startActivity(Intent.createChooser(intent, I18n.t(lang, "shareApp")))
                    },
                    modifier = Modifier.align(Alignment.BottomEnd).size(32.dp)
                ) {
                    Icon(
                        Icons.Default.Share,
                        contentDescription = "Share",
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                    )
                }
            }
        }

        if (!todayScheduleAvailable) {
            Text(
                text = I18n.t(lang, "noSchedule"),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }

        // Shift handoff flow is meaningful only when the factory schedule is known.
        if (todayScheduleAvailable) {
            ShiftHandoffFlowCard(state = state, cells = state.todayHandoff)
        }

        // Next 7 Days (including today)
        Text(
            text = I18n.t(lang, "next7Days").uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
            modifier = Modifier.padding(top = 8.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val personal = state.personal
            val brigade = state.brigade
            val todayColor = Color(0xFFF39C12L)
            
            (0..6).forEach { i ->
                val date = LocalDate.now().plusDays(i.toLong())
                val info = ScheduleEngine.dayInfo(personal, date.year, date.monthValue, date.dayOfMonth, brigade)
                val dShift = if (isPrivacy) info.factoryShift else info.effectiveShift
                val dayColor = state.shiftColor(dShift)
                val isToday = i == 0

                Card(
                    modifier = Modifier.weight(1f).height(85.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = dayColor),
                    border = if (isToday) androidx.compose.foundation.BorderStroke(2.dp, todayColor) else null,
                ) {
                    Box(Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = I18n.dayOfWeek(lang, date.dayOfWeek),
                                fontSize = 10.sp,
                                fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Bold,
                                color = if (isToday) todayColor else Color.White.copy(alpha = 0.8f)
                            )
                            Text(
                                text = date.dayOfMonth.toString(),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = I18n.shiftCode(dShift.code),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        val overtime = ScheduleEngine.overtimeBreakdown(
                            personal, date.year, date.monthValue, date.dayOfMonth, brigade
                        )
                        if (overtime.totalHours > 0.0 && !isPrivacy) {
                            Box(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(6.dp)
                                    .background(state.overtimeRateColor(overtime.highestRate), CircleShape)
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StatCard(
                title = I18n.t(lang, "vacLeft"),
                value = if (state.isScheduleAvailable) "${state.vacationLeft}/${state.vacationLimit}" else "—",
                subtitle = if (state.isScheduleAvailable) "${state.vacationUsedWorking} ${I18n.t(lang, "workingDays")}" else null,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            StatCard(
                title = I18n.t(lang, "untilFree"),
                value = untilFree?.let { "$it ${I18n.t(lang, "days")}" } ?: "—",
                subtitle = " ", // Using single space for alignment
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StatCard(
                title = I18n.t(lang, "plannedHours") + " · ${I18n.monthName(lang, state.month)}",
                value = if (state.isScheduleAvailable) "${state.plannedHours} h" else "—",
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            StatCard(
                title = I18n.t(lang, "overtime") + " · ${I18n.monthName(lang, state.month)}",
                value = "${if (state.monthOvertime % 1.0 == 0.0) state.monthOvertime.toInt() else state.monthOvertime} h",
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }

        if (!today.note.isNullOrBlank() && !isPrivacy) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(I18n.t(lang, "note"), fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text(today.note!!)
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                maxLines = 1
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                )
            }
        }
    }
}

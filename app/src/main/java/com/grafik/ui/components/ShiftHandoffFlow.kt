package com.grafik.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grafik.domain.HandoffCell
import com.grafik.domain.HandoffCellType
import com.grafik.ui.UiState
import com.grafik.util.I18n

/**
 * Reusable "SHIFT HANDOFF FLOW" card. Renders [cells] left-to-right with arrows,
 * colored by shift type, and overtime cells colored by rate.
 *
 * Cells are evenly stretched to fill the card width (`weight(1f)`) and centred,
 * mirroring the "next 7 days" block on the dashboard.
 */
@Composable
fun ShiftHandoffFlowCard(state: UiState, cells: List<HandoffCell>, modifier: Modifier = Modifier) {
    val lang = state.language
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "\u21C4",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = I18n.t(lang, "shiftHandoffFlow"),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                cells.forEachIndexed { index, cell ->
                    HandoffCellView(
                        state = state,
                        cell = cell,
                        modifier = Modifier.weight(1f).height(80.dp),
                    )
                    if (index < cells.lastIndex) {
                        Text(
                            text = "\u2192",
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                            fontSize = 16.sp,
                            modifier = Modifier.padding(horizontal = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HandoffCellView(state: UiState, cell: HandoffCell, modifier: Modifier = Modifier) {
    val lang = state.language
    val bg = if (cell.isOvertime) {
        state.overtimeRateColor(cell.overtimeBreakdown?.highestRate ?: 50)
    } else {
        state.shiftColor(cell.shift)
    }
    val onColor = if (bg.luminance() > 0.5f) Color(0xFF212121L) else Color.White

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        if (cell.isOvertime) {
            val hours = when (cell.type) {
                HandoffCellType.OT_BEFORE -> cell.overtime?.beforeHours ?: 0.0
                HandoffCellType.OT_AFTER -> cell.overtime?.afterHours ?: 0.0
                else -> 0.0
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "+${cell.overtimeBreakdown?.highestRate ?: 50}%",
                    color = onColor.copy(alpha = 0.85f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Text(
                    text = "${formatHours(hours)}h",
                    color = onColor,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        } else {
            val topText = when (cell.type) {
                HandoffCellType.PREV_SHIFT, HandoffCellType.NEXT_SHIFT -> cell.brigade?.id.orEmpty()
                HandoffCellType.CURRENT_SHIFT, HandoffCellType.TOMORROW -> cell.date.dayOfMonth.toString()
                else -> ""
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = topText,
                    color = onColor,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
                Text(
                    text = cell.shift.emoji,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
                cell.tagKey?.let {
                    Text(
                        text = I18n.t(lang, it),
                        color = onColor.copy(alpha = 0.85f),
                        fontSize = 9.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun formatHours(v: Double): String =
    if (v == v.toLong().toDouble()) v.toLong().toString() else v.toString()

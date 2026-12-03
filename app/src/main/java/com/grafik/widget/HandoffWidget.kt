package com.grafik.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.grafik.data.PersonalRepository
import com.grafik.domain.Brigade
import com.grafik.domain.HandoffCell
import com.grafik.domain.HandoffCellType
import com.grafik.domain.HandoffLogic
import com.grafik.domain.PersonalData
import com.grafik.domain.ShiftType
import com.grafik.util.I18n
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import kotlin.time.Duration.Companion.milliseconds

class HandoffWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = PersonalRepository(context)
        val personal = withTimeoutOrNull(1000.milliseconds) { repo.personalData.first() } ?: PersonalData()
        val lang = withTimeoutOrNull(1000.milliseconds) { repo.language.first() } ?: "uk"

        provideContent { HandoffWidgetContent(widgetDisplayData(personal), lang) }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        val repo = PersonalRepository(context)
        val personal = withTimeoutOrNull(1000.milliseconds) { repo.personalData.first() } ?: PersonalData()
        val lang = withTimeoutOrNull(1000.milliseconds) { repo.language.first() } ?: "uk"

        provideContent { HandoffWidgetContent(widgetDisplayData(personal), lang) }
    }
}

@Composable
private fun HandoffWidgetContent(personal: PersonalData, lang: String) {
    val brigade = Brigade.fromId(personal.myBrigadeId)
    val cells = HandoffLogic.chain(personal, brigade, LocalDate.now())

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(16.dp)
            .background(WidgetBackground)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${I18n.t(lang, "shiftHandoffFlow")} · ${I18n.t(lang, "brigade")} ${brigade.id}",
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = WhiteProvider),
        )
        Spacer(GlanceModifier.height(6.dp))
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            cells.forEachIndexed { index, cell ->
                HandoffCellView(
                    cell = cell,
                    lang = lang,
                    modifier = GlanceModifier.defaultWeight().height(56.dp),
                )
                if (index < cells.lastIndex) {
                    Text(
                        text = "\u2192",
                        style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = WhiteProvider),
                    )
                }
            }
        }
    }
}

@Composable
private fun HandoffCellView(cell: HandoffCell, lang: String, modifier: GlanceModifier = GlanceModifier) {
    val bg = if (cell.isOvertime) {
        overtimeColor(cell.overtimeBreakdown?.highestRate ?: 50)
    } else {
        getShiftColor(cell.shift)
    }

    val dayLabel = I18n.dayOfWeek(lang, cell.date.dayOfWeek)

    val statusText: String
    val valueText: String
    if (cell.isOvertime) {
        val hours = when (cell.type) {
            HandoffCellType.OT_BEFORE -> cell.overtime?.beforeHours ?: 0.0
            HandoffCellType.OT_AFTER -> cell.overtime?.afterHours ?: 0.0
            else -> 0.0
        }
        statusText = "+${cell.overtimeBreakdown?.highestRate ?: 50}%"
        valueText = "${formatHours(hours)}h"
    } else {
        statusText = when (cell.type) {
            HandoffCellType.PREV_SHIFT, HandoffCellType.NEXT_SHIFT -> cell.brigade?.id.orEmpty()
            else -> cell.date.dayOfMonth.toString()
        }
        valueText = if (cell.shift == ShiftType.FREE) I18n.t(lang, "dayOff") else cell.shift.emoji
    }

    Box(
        modifier = modifier
            .cornerRadius(8.dp)
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = dayLabel,
                style = TextStyle(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = WhiteProvider,
                    textAlign = TextAlign.Center,
                ),
            )
            Text(
                text = statusText,
                style = TextStyle(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = WhiteProvider,
                    textAlign = TextAlign.Center,
                ),
            )
            Text(
                text = valueText,
                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = WhiteProvider, textAlign = TextAlign.Center),
            )
        }
    }
}

private fun formatHours(v: Double): String =
    if (v == v.toLong().toDouble()) v.toLong().toString() else v.toString()

class HandoffWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HandoffWidget()
}

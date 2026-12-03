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
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.grafik.data.PersonalRepository
import com.grafik.domain.Brigade
import com.grafik.domain.PersonalData
import com.grafik.domain.ScheduleEngine
import com.grafik.util.I18n
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import kotlin.time.Duration.Companion.milliseconds

class DayWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = PersonalRepository(context)
        val personal = withTimeoutOrNull(2000.milliseconds) { repo.personalData.first() } ?: PersonalData()
        val lang = withTimeoutOrNull(2000.milliseconds) { repo.language.first() } ?: "uk"

        provideContent { DayWidgetContent(personal, lang) }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        val repo = PersonalRepository(context)
        val personal = withTimeoutOrNull(2000.milliseconds) { repo.personalData.first() } ?: PersonalData()
        val lang = withTimeoutOrNull(2000.milliseconds) { repo.language.first() } ?: "uk"

        provideContent { DayWidgetContent(personal, lang) }
    }
}

@Composable
private fun DayWidgetContent(personal: PersonalData, lang: String) {
    val today = LocalDate.now()
    val brigade = Brigade.fromId(personal.myBrigadeId)
    val info = ScheduleEngine.dayInfo(personal, today.year, today.monthValue, today.dayOfMonth, brigade)
    val displayShift = if (personal.privacyMode) info.factoryShift else info.effectiveShift
    val shiftColor = getShiftColor(displayShift)

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(16.dp)
            .background(WidgetBackground)
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = GlanceModifier.fillMaxWidth()
        ) {
            Text(
                text = displayShift.emoji,
                style = TextStyle(fontSize = 44.sp)
            )
            Spacer(GlanceModifier.height(4.dp))
            Text(
                text = if (displayShift == com.grafik.domain.ShiftType.FREE) I18n.t(lang, "dayOff") else I18n.shiftLabel(lang, displayShift.code),
                style = TextStyle(
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = WhiteProvider
                )
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = GlanceModifier.size(10.dp).background(shiftColor)
                ) {}
                Spacer(GlanceModifier.size(8.dp))
                Text(
                    text = "${I18n.t(lang, "brigade")} ${brigade.id}",
                    style = TextStyle(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = WhiteProvider
                    )
                )
            }
        }
    }
}

class DayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DayWidget()
}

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
import androidx.glance.layout.width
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

class WeekWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = PersonalRepository(context)
        val personal = withTimeoutOrNull(2000.milliseconds) { repo.personalData.first() } ?: PersonalData()
        val lang = withTimeoutOrNull(2000.milliseconds) { repo.language.first() } ?: "uk"

        provideContent { WeekWidgetContent(personal, lang) }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        val repo = PersonalRepository(context)
        val personal = withTimeoutOrNull(2000.milliseconds) { repo.personalData.first() } ?: PersonalData()
        val lang = withTimeoutOrNull(2000.milliseconds) { repo.language.first() } ?: "uk"

        provideContent { WeekWidgetContent(personal, lang) }
    }
}

@Composable
private fun WeekWidgetContent(personal: PersonalData, lang: String) {
    val brigade = Brigade.fromId(personal.myBrigadeId)
    val today = LocalDate.now()

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(16.dp)
            .background(WidgetBackground)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = I18n.t(lang, "next7Days"),
            style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = WhiteProvider)
        )
        Spacer(GlanceModifier.height(8.dp))
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            (0..6).forEach { i ->
                val date = today.plusDays(i.toLong())
                val info = ScheduleEngine.dayInfo(personal, date.year, date.monthValue, date.dayOfMonth, brigade)
                val displayShift = if (personal.privacyMode) info.factoryShift else info.effectiveShift
                val color = getShiftColor(displayShift)
                val isToday = i == 0

                Column(
                    modifier = GlanceModifier
                        .width(40.dp)
                        .padding(horizontal = 2.dp)
                        .cornerRadius(8.dp)
                        .then(
                            if (isToday) GlanceModifier.background(TodayProvider)
                            else GlanceModifier
                        )
                        .padding(if (isToday) 1.5.dp else 0.dp)
                        .cornerRadius(if (isToday) 7.dp else 8.dp)
                        .background(if (isToday) WidgetBackground else TransparentProvider),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = I18n.dayOfWeek(lang, date.dayOfWeek),
                        style = TextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isToday) TodayProvider else WhiteProvider
                        )
                    )
                    Box(
                        modifier = GlanceModifier
                            .size(30.dp)
                            .background(color),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = I18n.shiftCode(displayShift.code),
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = WhiteProvider
                            )
                        )
                        val overtime = ScheduleEngine.overtimeBreakdown(personal, info.year, info.month, info.day, brigade)
                        if (overtime.totalHours > 0.0 && !personal.privacyMode) {
                            Box(
                                modifier = GlanceModifier.fillMaxSize(),
                                contentAlignment = Alignment.TopEnd
                            ) {
                                Box(
                                    modifier = GlanceModifier
                                        .padding(2.dp)
                                        .size(3.dp)
                                        .background(overtimeColor(overtime.highestRate))
                                ) {}
                            }
                        }
                    }
                    Text(
                        text = date.dayOfMonth.toString(),
                        style = TextStyle(
                            fontSize = 9.sp, 
                            fontWeight = FontWeight.Medium, 
                            color = if (isToday) TodayProvider else WhiteProvider
                        )
                    )
                }
            }
        }
    }
}

class WeekWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WeekWidget()
}

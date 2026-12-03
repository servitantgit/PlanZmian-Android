package com.grafik.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.text.TextAlign
import com.grafik.data.PersonalRepository
import com.grafik.domain.Brigade
import com.grafik.domain.PersonalData
import com.grafik.domain.ScheduleEngine
import com.grafik.util.I18n
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import java.time.DayOfWeek
import kotlin.time.Duration.Companion.milliseconds
import java.time.LocalDate
import java.time.YearMonth

class MonthWidget : GlanceAppWidget() {
    
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = PersonalRepository(context)
        val personal = withTimeoutOrNull(1000.milliseconds) { repo.personalData.first() } ?: PersonalData()
        val lang = withTimeoutOrNull(1000.milliseconds) { repo.language.first() } ?: "uk"

        provideContent {
            val prefs = currentState<androidx.datastore.preferences.core.Preferences>()
            val monthOffset = prefs[androidx.datastore.preferences.core.intPreferencesKey("month_offset")] ?: 0
            MonthWidgetContent(personal, lang, monthOffset)
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        val repo = PersonalRepository(context)
        val personal = withTimeoutOrNull(1000.milliseconds) { repo.personalData.first() } ?: PersonalData()
        val lang = withTimeoutOrNull(1000.milliseconds) { repo.language.first() } ?: "uk"

        provideContent { MonthWidgetContent(personal, lang, 0) }
    }
}

@Composable
private fun MonthWidgetContent(personal: PersonalData, lang: String, monthOffset: Int) {
    val brigade = Brigade.fromId(personal.myBrigadeId)
    val displayDate = LocalDate.now().plusMonths(monthOffset.toLong())
    val year = displayDate.year
    val month = displayDate.monthValue
    val ym = YearMonth.of(year, month)
    val daysInMonth = ym.lengthOfMonth()
    val firstDow = ym.atDay(1).dayOfWeek
    val offset = (firstDow.value - DayOfWeek.MONDAY.value + 7) % 7

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(16.dp)
            .background(WidgetBackground)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        Row(
            modifier = GlanceModifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "<",
                modifier = GlanceModifier.padding(horizontal = 16.dp)
                    .clickable(actionRunCallback<MonthChangeCallback>(actionParametersOf(prefKey to -1))),
                style = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, color = WhiteProvider)
            )
            Text(
                text = "${I18n.monthName(lang, month)} $year",
                style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = WhiteProvider)
            )
            Text(
                text = ">",
                modifier = GlanceModifier.padding(horizontal = 16.dp)
                    .clickable(actionRunCallback<MonthChangeCallback>(actionParametersOf(prefKey to 1))),
                style = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, color = WhiteProvider)
            )
        }

        // Weekdays
        Row(modifier = GlanceModifier.fillMaxWidth().padding(bottom = 6.dp)) {
            listOf(
                DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY,
                DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY
            ).forEach { dow ->
                Text(
                    text = I18n.dayOfWeek(lang, dow),
                    modifier = GlanceModifier.defaultWeight(),
                    style = TextStyle(fontSize = 12.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, color = WhiteProvider)
                )
            }
        }

        // Grid
        val cells = buildList {
            repeat(offset) { add(null) }
            (1..daysInMonth).forEach { add(it) }
            while (size % 7 != 0) add(null)
        }

        cells.chunked(7).forEach { week ->
            Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                week.forEach { d ->
                    if (d == null) {
                        Spacer(modifier = GlanceModifier.defaultWeight())
                    } else {
                        val info = ScheduleEngine.dayInfo(personal, year, month, d, brigade)
                        val isPrivacy = personal.privacyMode
                        val displayShift = if (isPrivacy) info.factoryShift else info.effectiveShift
                        val baseColor = getShiftColor(displayShift)
                        val isToday = d == LocalDate.now().dayOfMonth && month == LocalDate.now().monthValue && year == LocalDate.now().year

                        Box(
                            modifier = GlanceModifier
                                .defaultWeight()
                                .padding(2.dp)
                                .cornerRadius(8.dp)
                                .then(
                                    if (isToday) GlanceModifier.background(TodayProvider)
                                    else GlanceModifier
                                )
                                .padding(if (isToday) 1.5.dp else 0.dp)
                                .cornerRadius(if (isToday) 7.dp else 8.dp)
                                .background(baseColor.copy(alpha = cellOpacityFloor(personal.cellOpacity))),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = d.toString(),
                                    style = TextStyle(
                                        fontSize = 14.sp, 
                                        fontWeight = FontWeight.Bold,
                                        color = if (isToday) TodayProvider else WhiteProvider
                                    )
                                )
                                Text(
                                    text = I18n.shiftCode(displayShift.code),
                                    style = TextStyle(
                                        fontSize = 13.sp, 
                                        fontWeight = FontWeight.Bold, 
                                        color = WhiteProvider
                                    )
                                )
                            }
                            val overtime = ScheduleEngine.overtimeBreakdown(personal, info.year, info.month, info.day, info.brigade)
                            if (overtime.totalHours > 0.0 && !isPrivacy) {
                                Box(
                                    modifier = GlanceModifier.fillMaxSize(),
                                    contentAlignment = Alignment.TopEnd
                                ) {
                                    Box(
                                        modifier = GlanceModifier
                                            .padding(2.dp)
                                            .background(overtimeColor(overtime.highestRate))
                                    ) {}
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private val prefKey = androidx.glance.action.ActionParameters.Key<Int>("change")

class MonthChangeCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: androidx.glance.action.ActionParameters) {
        val change = parameters[prefKey] ?: return
        updateAppWidgetState(context, glanceId) { prefs ->
            val key = androidx.datastore.preferences.core.intPreferencesKey("month_offset")
            val current = prefs[key] ?: 0
            prefs[key] = current + change
        }
        MonthWidget().update(context, glanceId)
    }
}

private fun cellOpacityFloor(value: Float): Float = value.coerceIn(0.85f, 1f)

class MonthWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MonthWidget()
}

package com.grafik.widget

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.grafik.data.PersonalRepository
import com.grafik.domain.Brigade
import com.grafik.domain.ScheduleEngine
import com.grafik.util.I18n
import kotlinx.coroutines.flow.first
import java.time.LocalDate

class ShiftWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = PersonalRepository(context)
        val personal = repo.personalData.first()
        val brigade = Brigade.fromId(personal.myBrigadeId)
        val lang = repo.language.first()

        val (todayInfo, tomorrowInfo) = computeShiftInfos(widgetDisplayData(personal), brigade)

        provideContent {
            WidgetContent(lang, brigade.id, todayInfo, tomorrowInfo)
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        val repo = PersonalRepository(context)
        val personal = repo.personalData.first()
        val brigade = Brigade.fromId(personal.myBrigadeId)
        val lang = repo.language.first()

        val (todayInfo, tomorrowInfo) = computeShiftInfos(widgetDisplayData(personal), brigade)

        provideContent {
            WidgetContent(lang, brigade.id, todayInfo, tomorrowInfo)
        }
    }

    private fun computeShiftInfos(
        personal: com.grafik.domain.PersonalData,
        brigade: Brigade,
    ): Pair<com.grafik.domain.DayInfo, com.grafik.domain.DayInfo> {
        val today = LocalDate.now()
        val todayInfo = ScheduleEngine.dayInfo(personal, today.year, today.monthValue, today.dayOfMonth, brigade)
        val tomorrow = today.plusDays(1)
        val tomorrowInfo = ScheduleEngine.dayInfo(personal, tomorrow.year, tomorrow.monthValue, tomorrow.dayOfMonth, brigade)
        return todayInfo to tomorrowInfo
    }

    @androidx.compose.runtime.Composable
    private fun WidgetContent(
        lang: String,
        brigadeId: String,
        todayInfo: com.grafik.domain.DayInfo,
        tomorrowInfo: com.grafik.domain.DayInfo
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(16.dp)
                .background(WidgetBackground)
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = I18n.t(lang, "today"),
                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = WhiteProvider)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                val color = getShiftColor(todayInfo.effectiveShift)
                Box(
                    modifier = GlanceModifier
                        .size(44.dp)
                        .cornerRadius(8.dp)
                        .background(color),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = I18n.shiftCode(todayInfo.effectiveShift.code),
                        style = TextStyle(
                            color = WhiteProvider,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                    )
                }
                Spacer(GlanceModifier.size(10.dp))
                Column {
                    Text(
                        text = I18n.shiftLabel(lang, todayInfo.effectiveShift.code),
                        style = TextStyle(
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = WhiteProvider
                        )
                    )
                    Text(
                        text = "${I18n.t(lang, "brigade")} $brigadeId",
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = WhiteProvider)
                    )
                }
            }

            Spacer(GlanceModifier.size(10.dp))

            Text(
                text = "${I18n.t(lang, "tomorrow")}: ${I18n.shiftCode(tomorrowInfo.effectiveShift.code)} (${I18n.shiftLabel(lang, tomorrowInfo.effectiveShift.code)})",
                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = WhiteProvider)
            )
        }
    }
}

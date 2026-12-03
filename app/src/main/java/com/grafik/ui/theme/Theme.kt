package com.grafik.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.grafik.domain.ShiftType

// Colors based on PWA screenshots
val ShiftMorning = Color(0xFFF1C40FL) // Yellow
val ShiftAfternoon = Color(0xFF2ECC71L) // Green
val ShiftNight = Color(0xFF3498DBL) // Blue
val ShiftVacation = Color(0xFF1ABC9CL) // Teal
val ShiftFree = Color(0xFF34495EL) // Gray/Dark

fun shiftContentColor(background: Color): Color =
    if (background.luminance() > 0.21f) Color(0xFF212121L) else Color.White

fun shiftColor(type: ShiftType): Color = when (type) {
    ShiftType.MORNING -> ShiftMorning
    ShiftType.AFTERNOON -> ShiftAfternoon
    ShiftType.NIGHT -> ShiftNight
    ShiftType.VACATION -> ShiftVacation
    ShiftType.FREE -> ShiftFree
    ShiftType.UNKNOWN -> Color(0xFF7F8C8DL)
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF3498DBL),
    background = Color(0xFFF5F6FAL),
    surface = Color(0xFFFFFFFFL),
    onBackground = Color(0xFF1C2833L),
    onSurface = Color(0xFF1C2833L),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF3498DBL),
    background = Color(0xFF1C2833L),
    surface = Color(0xFF2C3E50L),
    onBackground = Color(0xFFFDFEFEL),
    onSurface = Color(0xFFFDFEFEL),
)

@Composable
fun GrafikTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}

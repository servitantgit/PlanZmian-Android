package com.grafik.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeColorTest {
    @Test
    fun brightShiftBackgroundUsesDarkForeground() {
        assertEquals(Color(0xFF212121L), shiftContentColor(Color(0xFFF1C40FL)))
    }

    @Test
    fun mediumShiftBackgroundUsesDarkForeground() {
        assertEquals(Color(0xFF212121L), shiftContentColor(Color(0xFF3498DBL)))
    }

    @Test
    fun darkShiftBackgroundUsesLightForeground() {
        assertEquals(Color.White, shiftContentColor(Color(0xFF34495EL)))
    }
}

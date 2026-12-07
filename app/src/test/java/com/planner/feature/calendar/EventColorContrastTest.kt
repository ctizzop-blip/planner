package com.planner.feature.calendar

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.planner.domain.calendar.EventColors
import com.planner.ui.theme.aeroBasicDarkColors
import com.planner.ui.theme.aeroLightColors
import org.junit.Assert.assertTrue
import org.junit.Test

/** Text on event blocks must meet WCAG AA (4.5:1) on both gradient stops, for every preset color. */
class EventColorContrastTest {
    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance().toDouble() + 0.05
        val lb = b.luminance().toDouble() + 0.05
        return maxOf(la, lb) / minOf(la, lb)
    }

    @Test fun eventTextIsReadableInBothThemes() {
        for (colors in listOf(aeroLightColors(Color(0xFF6FA8DC)), aeroBasicDarkColors(Color(0xFF6FA8DC)))) {
            EventColors.ALL.forEach { argb ->
                val c = Color(argb)
                for (fill in listOf(eventFillTop(c, colors), eventFillBottom(c, colors))) {
                    val ratio = contrast(eventText(colors), fill)
                    assertTrue("dark=${colors.isDark} color=${Integer.toHexString(argb)} ratio=$ratio", ratio >= 4.5)
                }
            }
        }
    }
}

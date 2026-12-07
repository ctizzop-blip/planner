package com.planner.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.planner.domain.settings.GlassTintPreset
import com.planner.ui.theme.glass.compositeGlass
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Title text sits on glass. Verify WCAG AA (4.5:1) for the title text color against the glass
 * composited over both ends of the desktop gradient, at the brightest (gloss) and darkest
 * (below the gloss) points, for every tint the app can show.
 */
class GlassContrastTest {

    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance().toDouble() + 0.05
        val lb = b.luminance().toDouble() + 0.05
        return maxOf(la, lb) / minOf(la, lb)
    }

    private val hues: List<Color> =
        GlassTintPreset.entries.map { Color(it.argb) } +
            listOf(QuadrantHues.Do, QuadrantHues.Schedule, QuadrantHues.Delegate, QuadrantHues.Eliminate)

    private fun check(colors: AeroColors, tint: Color, label: String) {
        val glossTop = if (colors.isDark) GlassLayers.DARK_GLOSS_TOP else GlassLayers.LIGHT_GLOSS_TOP
        for (backdrop in listOf(colors.desktopTop, colors.desktopBottom)) {
            for (gloss in listOf(0f, glossTop)) {
                val surface = compositeGlass(colors, tint, backdrop, gloss)
                val ratio = contrast(colors.titleText, surface)
                assertTrue("$label backdrop=$backdrop gloss=$gloss ratio=$ratio", ratio >= 4.5)
            }
        }
    }

    @Test
    fun lightTitleTextMeetsAA() {
        for (hue in hues) {
            val colors = aeroLightColors(hue)
            check(colors, colors.glassTint, "light window $hue")
            check(colors, colors.glassFor(hue), "light quadrant $hue")
        }
    }

    @Test
    fun darkTitleTextMeetsAA() {
        for (hue in hues) {
            val colors = aeroBasicDarkColors(hue)
            check(colors, colors.glassTint, "dark window $hue")
            check(colors, colors.glassFor(hue), "dark quadrant $hue")
        }
    }

    @Test
    fun controlPanelPaneLinksMeetAA() {
        for (colors in listOf(aeroLightColors(Color(0xFF6FA8DC)), aeroBasicDarkColors(Color(0xFF6FA8DC)))) {
            for (bg in listOf(colors.panelPaneTop, colors.panelPaneBottom)) {
                assertTrue("link dark=${colors.isDark}", contrast(colors.link, bg) >= 4.5)
                assertTrue("heading dark=${colors.isDark}", contrast(colors.heading, bg) >= 4.5)
                assertTrue("text dark=${colors.isDark}", contrast(colors.text, bg) >= 4.5)
            }
        }
    }

    @Test
    fun bodyTextMeetsAA() {
        for (colors in listOf(aeroLightColors(Color(0xFF6FA8DC)), aeroBasicDarkColors(Color(0xFF6FA8DC)))) {
            assertTrue(contrast(colors.text, colors.windowBody) >= 4.5)
            assertTrue(contrast(colors.text, colors.contentPane) >= 4.5)
            assertTrue(contrast(colors.textSecondary, colors.contentPane) >= 4.5)
            assertTrue(contrast(colors.heading, colors.contentPane) >= 4.5)
            assertTrue(contrast(colors.link, colors.contentPane) >= 4.5)
        }
    }
}

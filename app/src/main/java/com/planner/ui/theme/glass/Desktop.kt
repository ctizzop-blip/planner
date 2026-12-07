package com.planner.ui.theme.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.toSize
import com.planner.ui.theme.AeroColors
import com.planner.ui.theme.AeroTheme

/** Size of the desktop canvas, so glass panes can draw a blurred copy of what lies behind them. */
@Stable
class DesktopBackdrop {
    var size by mutableStateOf(Size.Zero)
}

val LocalDesktopBackdrop = staticCompositionLocalOf<DesktopBackdrop?> { null }

/**
 * The app's "desktop": a diagonal blue gradient with soft light streaks, drawn in code.
 * It must sit at the root of the window, since glass panes align their backdrop copy to the root.
 */
@Composable
fun DesktopBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val colors = AeroTheme.colors
    val backdrop = remember { DesktopBackdrop() }
    CompositionLocalProvider(LocalDesktopBackdrop provides backdrop) {
        Box(
            modifier
                .onSizeChanged { backdrop.size = it.toSize() }
                .drawBehind { drawDesktop(colors, size) },
            content = content,
        )
    }
}

/** Draws the desktop for a canvas of [desktopSize]; used by the background and the glass backdrop. */
fun DrawScope.drawDesktop(colors: AeroColors, desktopSize: Size) {
    val w = desktopSize.width
    val h = desktopSize.height
    if (w <= 0f || h <= 0f) return
    drawRect(
        Brush.linearGradient(
            colors = listOf(colors.desktopTop, colors.desktopBottom),
            start = Offset(0f, 0f),
            end = Offset(w, h),
        ),
        size = desktopSize,
    )
    // Soft glow low on the right, like light falling across the desktop.
    drawCircle(
        Brush.radialGradient(
            colors = listOf(colors.desktopStreak.copy(alpha = colors.desktopStreak.alpha * 1.6f), Color.Transparent),
            center = Offset(w * 0.85f, h * 0.8f),
            radius = maxOf(w, h) * 0.6f,
        ),
        radius = maxOf(w, h) * 0.6f,
        center = Offset(w * 0.85f, h * 0.8f),
    )
    // Diagonal streaks: thin parallelograms with a feathered cross-gradient.
    val streaks = floatArrayOf(-0.10f, 0.08f, 0.22f, 0.47f, 0.70f)
    val widths = floatArrayOf(0.10f, 0.03f, 0.16f, 0.05f, 0.12f)
    for (i in streaks.indices) {
        val x0 = streaks[i] * w
        val sw = widths[i] * w
        val dx = h * 0.55f
        val path = Path().apply {
            moveTo(x0, 0f)
            lineTo(x0 + sw, 0f)
            lineTo(x0 + sw + dx, h)
            lineTo(x0 + dx, h)
            close()
        }
        drawPath(
            path,
            Brush.linearGradient(
                colors = listOf(Color.Transparent, colors.desktopStreak, Color.Transparent),
                start = Offset(x0, 0f),
                end = Offset(x0 + sw, 0f),
            ),
        )
    }
}

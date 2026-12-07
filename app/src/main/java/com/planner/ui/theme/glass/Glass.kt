package com.planner.ui.theme.glass

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import com.planner.ui.theme.AeroColors
import com.planner.ui.theme.AeroTheme
import com.planner.ui.theme.GlassLayers

/**
 * Paints Aero glass filling its parent: (API 31+) a blurred copy of the desktop behind it,
 * then the tint, a white wash and a top gloss band.
 *
 * @param glossHeight height of the gloss band for a given pane size.
 * @param cutout an area left unpainted (e.g. a window's opaque client area) to avoid overdraw.
 */
@Composable
fun GlassBackground(
    tint: Color,
    modifier: Modifier = Modifier,
    glossHeight: (Size) -> Float = { it.height * 0.5f },
    cutout: (Size) -> Rect? = { null },
    blurBackdrop: Boolean = true,
    style: GlassStyle? = null,
) {
    val colors = AeroTheme.colors
    val backdrop = LocalDesktopBackdrop.current
    // Low-RAM devices skip the blur (an offscreen layer per glass surface) and use the plain fallback.
    val lowRam = LocalLowRamDevice.current
    val useBlur = blurBackdrop && !lowRam && backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    var origin by remember { mutableStateOf(Offset.Zero) }
    val blurPx = with(LocalDensity.current) { GlassLayers.BLUR_RADIUS_DP * density }
    Box(modifier.onGloballyPositioned { origin = it.positionInRoot() }) {
        if (useBlur) {
            Spacer(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        renderEffect = BlurEffect(blurPx, blurPx, TileMode.Clamp)
                        clip = true
                    }
                    .drawBehind {
                        withCutout(cutout(size)) {
                            translate(-origin.x, -origin.y) { drawDesktop(colors, backdrop.size) }
                        }
                    },
            )
        }
        Spacer(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    withCutout(cutout(size)) { drawGlass(colors, tint, glossHeight(size), style) }
                },
        )
    }
}

private inline fun DrawScope.withCutout(cutout: Rect?, block: DrawScope.() -> Unit) {
    if (cutout == null) block()
    else clipRect(cutout.left, cutout.top, cutout.right, cutout.bottom, ClipOp.Difference, block)
}

/** Overrides for the white layers, e.g. the darker smoked glass of the taskbar. */
data class GlassStyle(val wash: Float, val glossTop: Float, val glossBottom: Float) {
    companion object {
        val Smoked = GlassStyle(wash = 0f, glossTop = 0.20f, glossBottom = 0.05f)
    }
}

/** The tint + wash + gloss stack. Keep in sync with [GlassLayers] (verified by GlassContrastTest). */
fun DrawScope.drawGlass(colors: AeroColors, tint: Color, glossHeight: Float, style: GlassStyle? = null) {
    val wash = style?.wash ?: if (colors.isDark) GlassLayers.DARK_WASH else GlassLayers.LIGHT_WASH
    val glossTop = style?.glossTop ?: if (colors.isDark) GlassLayers.DARK_GLOSS_TOP else GlassLayers.LIGHT_GLOSS_TOP
    val glossBottom = style?.glossBottom ?: if (colors.isDark) GlassLayers.DARK_GLOSS_BOTTOM else GlassLayers.LIGHT_GLOSS_BOTTOM
    drawRect(tint)
    drawRect(Color.White.copy(alpha = wash))
    if (glossHeight > 0f) {
        drawRect(
            Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = glossTop), Color.White.copy(alpha = glossBottom)),
                startY = 0f,
                endY = glossHeight,
            ),
            size = Size(size.width, glossHeight),
        )
    }
}

/** Composites the glass stack over an opaque backdrop color (pure math; used by tests). */
fun compositeGlass(colors: AeroColors, tint: Color, backdrop: Color, glossAlpha: Float): Color {
    fun over(top: Color, bottom: Color): Color {
        val a = top.alpha
        return Color(
            red = top.red * a + bottom.red * (1 - a),
            green = top.green * a + bottom.green * (1 - a),
            blue = top.blue * a + bottom.blue * (1 - a),
            alpha = 1f,
        )
    }
    val wash = if (colors.isDark) GlassLayers.DARK_WASH else GlassLayers.LIGHT_WASH
    var c = over(tint, backdrop)
    c = over(Color.White.copy(alpha = wash), c)
    c = over(Color.White.copy(alpha = glossAlpha), c)
    return c
}

/** True on devices Android flags as low-RAM; glass then skips the backdrop blur. */
val LocalLowRamDevice = androidx.compose.runtime.staticCompositionLocalOf { false }

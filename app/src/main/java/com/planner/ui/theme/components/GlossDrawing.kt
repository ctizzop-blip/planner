package com.planner.ui.theme.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import com.planner.ui.theme.GlossColors

/** Draws a two-tone glossy control body (light top half, darker bottom half). */
internal fun DrawScope.drawGlossBody(c: GlossColors, corner: Float, split: Float = 0.5f) {
    val w = size.width
    val h = size.height
    val path = Path().apply { addRoundRect(RoundRect(0f, 0f, w, h, CornerRadius(corner))) }
    clipPath(path) {
        val mid = h * split
        drawRect(Brush.verticalGradient(listOf(c.top1, c.top2), startY = 0f, endY = mid), size = Size(w, mid))
        drawRect(
            Brush.verticalGradient(listOf(c.bottom1, c.bottom2), startY = mid, endY = h),
            topLeft = Offset(0f, mid),
            size = Size(w, h - mid),
        )
    }
    val px = 1f * density
    // 1px inner highlight then the outer border.
    drawRoundRect(
        c.innerHighlight,
        topLeft = Offset(px * 1.5f, px * 1.5f),
        size = Size(w - px * 3f, h - px * 3f),
        cornerRadius = CornerRadius((corner - px).coerceAtLeast(0f)),
        style = Stroke(px),
    )
    drawRoundRect(
        c.border,
        topLeft = Offset(px / 2, px / 2),
        size = Size(w - px, h - px),
        cornerRadius = CornerRadius(corner),
        style = Stroke(px),
    )
}

/** Soft outer glow around a rounded rect, drawn outside the bounds (for focus/press). */
internal fun DrawScope.drawOuterGlow(color: Color, corner: Float, strength: Float, spreadDp: Float = 3f) {
    if (strength <= 0f) return
    val steps = 3
    val spread = spreadDp * density
    for (i in 1..steps) {
        val inset = -spread * i / steps
        drawRoundRect(
            color.copy(alpha = color.alpha * strength * (0.55f - i * 0.15f)),
            topLeft = Offset(inset, inset),
            size = Size(size.width - inset * 2, size.height - inset * 2),
            cornerRadius = CornerRadius(corner - inset),
            style = Stroke(spread / steps * 1.4f),
        )
    }
}

/** Explorer-style selection/hover fill with a rounded border and an inner white line. */
internal fun DrawScope.drawSelection(top: Color, bottom: Color, border: Color, corner: Float, alpha: Float) {
    if (alpha <= 0f) return
    drawRoundRect(
        Brush.verticalGradient(listOf(top.copy(alpha = top.alpha * alpha), bottom.copy(alpha = bottom.alpha * alpha))),
        cornerRadius = CornerRadius(corner),
    )
    val px = density
    drawRoundRect(
        Color.White.copy(alpha = 0.6f * alpha),
        topLeft = Offset(px * 1.5f, px * 1.5f),
        size = Size(size.width - px * 3, size.height - px * 3),
        cornerRadius = CornerRadius((corner - px).coerceAtLeast(0f)),
        style = Stroke(px),
    )
    drawRoundRect(
        border.copy(alpha = border.alpha * alpha),
        topLeft = Offset(px / 2, px / 2),
        size = Size(size.width - px, size.height - px),
        cornerRadius = CornerRadius(corner),
        style = Stroke(px),
    )
}

/** Public entry point for the Explorer selection look, for feature rows with custom gestures. */
fun DrawScope.drawSelectionPublic(top: Color, bottom: Color, border: Color, corner: Float, alpha: Float) =
    drawSelection(top, bottom, border, corner, alpha)

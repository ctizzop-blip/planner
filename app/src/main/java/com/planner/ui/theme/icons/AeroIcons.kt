package com.planner.ui.theme.icons

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Original icon set for Planner. Colorful "glossy" icons for the taskbar; single-color glyphs
 * (filled black, meant to be tinted) for controls. All drawn on a 24×24 viewport.
 */
object AeroIcons {

    // ---------- Colorful taskbar icons ----------

    val Calendar: ImageVector by lazy {
        icon("Calendar") {
            path(rr(3f, 4f, 18f, 17f, 1.6f), fill = vgrad(4f, 21f, 0xFFFFFFFF, 0xFFD3E1EF), stroke = 0xFF2F5F8F, strokeWidth = 0.9f)
            path("M3,5.6 Q3,4 4.6,4 H19.4 Q21,4 21,5.6 V9 H3 Z", fill = vgrad(4f, 9f, 0xFF67A9E3, 0xFF1F5F9F))
            path("M3,4.2 H21 V6.3 H3 Z", fill = SolidColor(Color(0x55FFFFFF)))
            path("M7.5,2.5 V6.2 M16.5,2.5 V6.2", stroke = 0xFF55616E, strokeWidth = 1.7f)
            val cells = StringBuilder()
            for (row in 0 until 3) for (col in 0 until 4) {
                if (row == 1 && col == 2) continue
                cells.append(rr(5f + col * 3.6f, 10.6f + row * 3.4f, 2.4f, 2.2f, 0.4f))
            }
            path(cells.toString(), fill = SolidColor(Color(0xFF5E8BBA)))
            path(rr(5f + 2 * 3.6f, 10.6f + 3.4f, 2.4f, 2.2f, 0.4f), fill = SolidColor(Color(0xFFE5564B)))
        }
    }

    val Tasks: ImageVector by lazy {
        icon("Tasks") {
            val quads = listOf(
                Triple(3f, 3f, 0xFFF08A84 to 0xFFC0392B),
                Triple(13f, 3f, 0xFF8EC2F2 to 0xFF2E6FB5),
                Triple(3f, 13f, 0xFFF8CF7E to 0xFFD9881C),
                Triple(13f, 13f, 0xFFD6D6D6 to 0xFF8A8A8A),
            )
            for ((x, y, c) in quads) {
                path(rr(x, y, 8f, 8f, 1.4f), fill = vgrad(y, y + 8f, c.first, c.second), stroke = 0x66000000, strokeWidth = 0.6f)
                path(rr(x + 0.6f, y + 0.6f, 6.8f, 3.4f, 1f), fill = SolidColor(Color(0x66FFFFFF)))
            }
            path("M4.8,7.3 L6.6,9.1 L9.4,5.2", stroke = 0xFFFFFFFF, strokeWidth = 1.6f)
        }
    }

    val Calculator: ImageVector by lazy {
        icon("Calculator") {
            path(rr(4f, 2f, 16f, 20f, 2f), fill = vgrad(2f, 22f, 0xFFEEF2F7, 0xFFAEBBC9), stroke = 0xFF44546A, strokeWidth = 0.9f)
            path(rr(6f, 4f, 12f, 4.6f, 0.8f), fill = vgrad(4f, 8.6f, 0xFFFAFDFF, 0xFFC9DFF3), stroke = 0xFF6D8299, strokeWidth = 0.6f)
            path("M14,6.9 H16.6", stroke = 0xFF2B3A4A, strokeWidth = 0.9f)
            for (row in 0 until 3) for (col in 0 until 3) {
                val orange = row == 2 && col == 2
                val x = 6f + col * 4.3f
                val y = 10.4f + row * 3.7f
                path(
                    rr(x, y, 3.4f, 2.8f, 0.6f),
                    fill = if (orange) vgrad(y, y + 2.8f, 0xFFFFE2A6, 0xFFF0962E) else vgrad(y, y + 2.8f, 0xFFFFFFFF, 0xFFC7D1DC),
                    stroke = if (orange) 0xFF9B6317 else 0xFF7A8796,
                    strokeWidth = 0.45f,
                )
            }
        }
    }

    val Settings: ImageVector by lazy {
        icon("Settings") {
            path(rr(3f, 3f, 18f, 18f, 2.4f), fill = vgrad(3f, 21f, 0xFF7DBBEE, 0xFF1D5C9C), stroke = 0xFF163F66, strokeWidth = 0.9f)
            path(rr(3.6f, 3.6f, 16.8f, 7.6f, 2f), fill = SolidColor(Color(0x40FFFFFF)))
            path("M6,8 H18 M6,12 H18 M6,16 H18", stroke = 0xD9FFFFFF, strokeWidth = 1.2f)
            path(circle(10f, 8f, 1.8f) + circle(15f, 12f, 1.8f) + circle(8.5f, 16f, 1.8f),
                fill = vgrad(6f, 18f, 0xFFFFFFFF, 0xFFBCD0E6), stroke = 0xFF163F66, strokeWidth = 0.7f)
        }
    }

    val InfoBalloon: ImageVector by lazy {
        icon("Info") {
            path(circle(12f, 12f, 9.5f), fill = vgrad(2.5f, 21.5f, 0xFF7FC0F5, 0xFF1A5FA8), stroke = 0xFF123F70, strokeWidth = 0.8f)
            path("M5,9 Q12,2 19,9 Q12,7 5,9 Z", fill = SolidColor(Color(0x66FFFFFF)))
            path("M12,10.5 V17", stroke = 0xFFFFFFFF, strokeWidth = 2.2f)
            path(circle(12f, 7.4f, 1.3f), fill = SolidColor(Color.White))
        }
    }

    val Bell: ImageVector by lazy {
        icon("Bell") {
            path("M12,3 C8,3 6.5,6 6.5,9.5 V14 L4.5,17 H19.5 L17.5,14 V9.5 C17.5,6 16,3 12,3 Z",
                fill = vgrad(3f, 17f, 0xFFFFE9A6, 0xFFE0A21C), stroke = 0xFF8A5A0A, strokeWidth = 0.8f)
            path("M9.5,18 Q12,21.5 14.5,18 Z", fill = SolidColor(Color(0xFF8A5A0A)))
            path("M8.5,6 Q10,4.2 12,4.2", stroke = 0x99FFFFFF, strokeWidth = 1.2f)
        }
    }

    // ---------- Tintable glyphs ----------

    val Close: ImageVector by lazy { glyph("Close") { path("M6.5,6.5 L17.5,17.5 M17.5,6.5 L6.5,17.5", stroke = 0xFF000000, strokeWidth = 2.6f) } }
    val Check: ImageVector by lazy { glyph("Check") { path("M5,12.5 L10,17 L19,7", stroke = 0xFF000000, strokeWidth = 2.8f) } }
    val ChevronDown: ImageVector by lazy { glyph("ChevronDown") { path("M7,10 L12,15 L17,10 Z", fill = SolidColor(Color.Black)) } }
    val TriangleUp: ImageVector by lazy { glyph("TriangleUp") { path("M6,15 L12,8.5 L18,15 Z", fill = SolidColor(Color.Black)) } }
    val TriangleDown: ImageVector by lazy { glyph("TriangleDown") { path("M6,9 L12,15.5 L18,9 Z", fill = SolidColor(Color.Black)) } }
    val TriangleLeft: ImageVector by lazy { glyph("TriangleLeft") { path("M15,6 L8.5,12 L15,18 Z", fill = SolidColor(Color.Black)) } }
    val TriangleRight: ImageVector by lazy { glyph("TriangleRight") { path("M9,6 L15.5,12 L9,18 Z", fill = SolidColor(Color.Black)) } }
    val Plus: ImageVector by lazy { glyph("Plus") { path("M12,5 V19 M5,12 H19", stroke = 0xFF000000, strokeWidth = 2.4f) } }
    val Link: ImageVector by lazy {
        glyph("Link") {
            path("M10,14 L14,10", stroke = 0xFF000000, strokeWidth = 2.2f)
            path("M10.5,8.5 L12.4,6.6 A3.4,3.4 0 0,1 17.4,11.6 L15.5,13.5", stroke = 0xFF000000, strokeWidth = 2.2f)
            path("M13.5,15.5 L11.6,17.4 A3.4,3.4 0 0,1 6.6,12.4 L8.5,10.5", stroke = 0xFF000000, strokeWidth = 2.2f)
        }
    }
    val Edit: ImageVector by lazy {
        glyph("Edit") {
            path("M4,20 L5,15.5 L15.5,5 L19,8.5 L8.5,19 Z M14,6.5 L17.5,10", stroke = 0xFF000000, strokeWidth = 1.8f)
        }
    }
    val Delete: ImageVector by lazy {
        glyph("Delete") {
            path("M5,7 H19 M10,7 V4.5 H14 V7 M7,7 L8,20 H16 L17,7 M10.5,10.5 V16.5 M13.5,10.5 V16.5", stroke = 0xFF000000, strokeWidth = 1.8f)
        }
    }

    // ---------- helpers ----------

    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply(block).build()

    private fun glyph(name: String, block: ImageVector.Builder.() -> Unit) = icon(name, block)

    private fun ImageVector.Builder.path(
        d: String,
        fill: Brush? = null,
        stroke: Number? = null,
        strokeWidth: Float = 1f,
    ) {
        addPath(
            pathData = addPathNodes(d),
            fill = fill,
            stroke = stroke?.let { SolidColor(Color(it.toLong())) },
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }

    private fun vgrad(y0: Float, y1: Float, top: Long, bottom: Long): Brush =
        Brush.linearGradient(listOf(Color(top), Color(bottom)), start = Offset(0f, y0), end = Offset(0f, y1))

    /** Rounded-rectangle path data. */
    private fun rr(x: Float, y: Float, w: Float, h: Float, r: Float): String =
        "M${x + r},$y H${x + w - r} Q${x + w},$y ${x + w},${y + r} V${y + h - r} " +
            "Q${x + w},${y + h} ${x + w - r},${y + h} H${x + r} Q$x,${y + h} $x,${y + h - r} " +
            "V${y + r} Q$x,$y ${x + r},$y Z "

    private fun circle(cx: Float, cy: Float, r: Float): String =
        "M${cx - r},$cy A$r,$r 0 1,0 ${cx + r},$cy A$r,$r 0 1,0 ${cx - r},$cy Z "
}

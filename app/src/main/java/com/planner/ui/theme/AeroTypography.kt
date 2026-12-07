package com.planner.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.planner.R

/** Noto Sans (SIL Open Font License, bundled in res/font). */
val NotoSans = FontFamily(
    Font(R.font.noto_sans_regular, FontWeight.Normal),
    Font(R.font.noto_sans_semibold, FontWeight.SemiBold),
    Font(R.font.noto_sans_bold, FontWeight.Bold),
)

@Immutable
data class AeroTypography(
    val windowTitle: TextStyle,
    val heading: TextStyle,
    val subheading: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val small: TextStyle,
)

// Noto Sans runs a little wider than the Segoe-like proportions we're after; a hair of
// negative tracking brings it closer.
private val Tracking = (-0.1).sp

fun aeroTypography(colors: AeroColors): AeroTypography {
    val base = TextStyle(fontFamily = NotoSans, letterSpacing = Tracking, color = colors.text)
    return AeroTypography(
        windowTitle = base.copy(
            fontSize = 15.sp, lineHeight = 20.sp, color = colors.titleText,
            shadow = Shadow(color = colors.titleGlow, offset = Offset.Zero, blurRadius = 14f),
        ),
        heading = base.copy(
            fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, color = colors.heading,
        ),
        subheading = base.copy(
            fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, color = colors.heading,
        ),
        body = base.copy(fontSize = 14.sp, lineHeight = 20.sp),
        bodyStrong = base.copy(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
        small = base.copy(fontSize = 12.sp, lineHeight = 16.sp, color = colors.textSecondary),
    )
}

/** Glow behind light text on dark glass (used by the taskbar balloon and badges). */
fun TextStyle.withGlow(glow: Color, radius: Float = 12f) =
    copy(shadow = Shadow(color = glow, offset = Offset.Zero, blurRadius = radius))

package com.planner.ui.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.planner.ui.theme.interaction.GlowIndication

val LocalAeroColors = staticCompositionLocalOf { aeroLightColors(Color(0xFF6FA8DC)) }
val LocalAeroTypography = staticCompositionLocalOf { aeroTypography(aeroLightColors(Color(0xFF6FA8DC))) }

object AeroTheme {
    val colors: AeroColors
        @Composable @ReadOnlyComposable get() = LocalAeroColors.current
    val typography: AeroTypography
        @Composable @ReadOnlyComposable get() = LocalAeroTypography.current
}

/**
 * Material 3 is kept as the base (so any stray Material component still matches), but ripples are
 * disabled and replaced by [GlowIndication], and all styling comes from [AeroColors]/[AeroTypography].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AeroTheme(
    darkTheme: Boolean,
    tintHue: Color = Color(0xFF6FA8DC),
    content: @Composable () -> Unit,
) {
    val colors = remember(darkTheme, tintHue) {
        if (darkTheme) aeroBasicDarkColors(tintHue) else aeroLightColors(tintHue)
    }
    val typography = remember(colors) { aeroTypography(colors) }
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = colors.accent, onPrimary = Color.White,
            background = colors.windowBody, onBackground = colors.text,
            surface = colors.contentPane, onSurface = colors.text,
            outline = colors.paneBorder,
        )
    } else {
        lightColorScheme(
            primary = colors.accent, onPrimary = Color.White,
            background = colors.windowBody, onBackground = colors.text,
            surface = colors.contentPane, onSurface = colors.text,
            outline = colors.paneBorder,
        )
    }
    val materialType = Typography(
        bodyLarge = typography.body, bodyMedium = typography.body, bodySmall = typography.small,
        titleMedium = typography.windowTitle, titleLarge = typography.heading, labelLarge = typography.body,
    )
    MaterialTheme(colorScheme = scheme, typography = materialType) {
        CompositionLocalProvider(
            LocalAeroColors provides colors,
            LocalAeroTypography provides typography,
            LocalIndication provides GlowIndication(colors.focusGlow),
            LocalRippleConfiguration provides null,
            LocalContentColor provides colors.text,
            LocalTextStyle provides typography.body,
            LocalTextSelectionColors provides TextSelectionColors(
                handleColor = colors.accent,
                backgroundColor = colors.accent.copy(alpha = 0.35f),
            ),
            content = content,
        )
    }
}

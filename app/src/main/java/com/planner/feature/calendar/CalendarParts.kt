package com.planner.feature.calendar

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.planner.ui.theme.AeroColors
import com.planner.ui.theme.AeroShapes
import com.planner.ui.theme.AeroTheme
import com.planner.ui.theme.components.GlossyButton
import com.planner.ui.theme.glass.GlassBackground
import com.planner.ui.theme.icons.AeroIcons

/**
 * Glass header of the calendar flyout: ◄ title ►. Tapping the title zooms out (when [onTitleClick]
 * is set), like the Win7 taskbar calendar.
 */
@Composable
fun CalendarHeader(
    title: String,
    previousLabel: String,
    nextLabel: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    onTitleClick: (() -> Unit)? = null,
    titleClickLabel: String? = null,
) {
    val colors = AeroTheme.colors
    Box(modifier.fillMaxWidth().clip(AeroShapes.Control)) {
        GlassBackground(tint = colors.glassTint, modifier = Modifier.matchParentSize(), blurBackdrop = false)
        Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            HeaderArrow(left = true, description = previousLabel, onClick = onPrevious)
            Text(
                title,
                style = AeroTheme.typography.windowTitle,
                color = colors.titleText,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(AeroShapes.Control)
                    .then(
                        if (onTitleClick != null) Modifier.clickable(role = Role.Button, onClickLabel = titleClickLabel, onClick = onTitleClick)
                        else Modifier,
                    )
                    .heightIn(min = if (com.planner.ui.theme.LocalCompactHeight.current) 30.dp else 40.dp)
                    .padding(vertical = if (com.planner.ui.theme.LocalCompactHeight.current) 4.dp else 9.dp)
                    .semantics { heading() },
            )
            HeaderArrow(left = false, description = nextLabel, onClick = onNext)
        }
    }
}

@Composable
private fun HeaderArrow(left: Boolean, description: String, onClick: () -> Unit) {
    GlossyButton(
        onClick = onClick,
        minHeight = if (com.planner.ui.theme.LocalCompactHeight.current) 30.dp else 40.dp,
        minWidth = 48.dp,
        contentPadding = PaddingValues(6.dp),
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        Icon(if (left) AeroIcons.TriangleLeft else AeroIcons.TriangleRight, null, Modifier.size(14.dp))
    }
}

/** Light tinted fill for event blocks/chips so text stays dark and readable (light mode). */
fun eventFillTop(color: Color, colors: AeroColors): Color =
    if (colors.isDark) lerp(color, Color(0xFF1E1E1E), 0.55f) else lerp(color, Color.White, 0.80f)

fun eventFillBottom(color: Color, colors: AeroColors): Color =
    if (colors.isDark) lerp(color, Color(0xFF1E1E1E), 0.65f) else lerp(color, Color.White, 0.66f)

fun eventBorder(color: Color, colors: AeroColors): Color =
    if (colors.isDark) lerp(color, Color.White, 0.15f) else lerp(color, Color.Black, 0.15f)

/** Text on event fills: dark in Aero, near-white in Basic Dark (both ≥ 4.5:1 for the presets). */
fun eventText(colors: AeroColors): Color = if (colors.isDark) Color(0xFFF2F2F2) else Color(0xFF1E1E1E)

/** A tiny color square used in lists. */
@Composable
fun ColorSwatch(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(12.dp)
            .clip(AeroShapes.Small)
            .then(Modifier.semantics { }),
    ) {
        androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
            drawRect(color)
            drawRect(Color.Black.copy(alpha = 0.25f), style = androidx.compose.ui.graphics.drawscope.Stroke(density))
        }
    }
}

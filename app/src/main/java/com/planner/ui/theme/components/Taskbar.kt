package com.planner.ui.theme.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.planner.ui.theme.AeroTheme
import com.planner.ui.theme.glass.GlassBackground

/** Dark translucent glass strip along the bottom edge; extends behind the navigation bar. */
@Composable
fun AeroTaskbar(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Box(modifier.fillMaxWidth()) {
        TaskbarGlass(vertical = false)
        Row(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .height(60.dp)
                .padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/**
 * The same taskbar docked on the left edge, for short windows (square displays, landscape
 * phones) where height is scarcer than width. Extends behind the status and navigation bars.
 */
@Composable
fun AeroSideTaskbar(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Box(modifier.fillMaxHeight()) {
        TaskbarGlass(vertical = true)
        Column(
            Modifier
                .fillMaxHeight()
                .windowInsetsPadding(
                    WindowInsets.systemBars.union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Start + WindowInsetsSides.Vertical),
                )
                .width(56.dp)
                .padding(horizontal = 5.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
    }
}

@Composable
private fun BoxScope.TaskbarGlass(vertical: Boolean) {
    val colors = AeroTheme.colors
    GlassBackground(
        tint = colors.taskbarTint,
        modifier = Modifier.matchParentSize(),
        glossHeight = { it.height * if (vertical) 0.2f else 0.45f },
        style = com.planner.ui.theme.glass.GlassStyle.Smoked,
    )
    Spacer(
        Modifier
            .matchParentSize()
            .drawBehind {
                // Inner edge: dark line then a bright line, like the edge of a glass pane.
                if (vertical) {
                    val x = size.width - density / 2
                    drawLine(Color.Black.copy(alpha = 0.6f), Offset(x, 0f), Offset(x, size.height), density)
                    drawLine(Color.White.copy(alpha = 0.35f), Offset(x - density, 0f), Offset(x - density, size.height), density)
                } else {
                    drawLine(Color.Black.copy(alpha = 0.6f), Offset(0f, 0f), Offset(size.width, 0f), density)
                    drawLine(Color.White.copy(alpha = 0.35f), Offset(0f, density), Offset(size.width, density), density)
                }
            },
    )
}

/**
 * Large icon button on the taskbar. The selected button sits on a lighter glowing glass tile;
 * pressing brightens it with a stronger glow. Long press shows a tooltip with [label].
 */
@Composable
fun RowScope.TaskbarButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) = TaskbarTile(icon, label, selected, onClick, modifier.weight(1f).widthIn(max = 96.dp).fillMaxHeight(), iconSize = 34.dp)

/** A button on the side taskbar: a square tile the width of the bar. */
@Composable
fun ColumnScope.TaskbarButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) = TaskbarTile(icon, label, selected, onClick, modifier.fillMaxWidth().weight(1f, fill = false).height(50.dp), iconSize = 30.dp)

@Composable
private fun TaskbarTile(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    iconSize: Dp,
) {
    val colors = AeroTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val sel by animateFloatAsState(if (selected) 1f else 0f, tween(220), label = "tbSel")
    val press by animateFloatAsState(if (pressed) 1f else 0f, tween(if (pressed) 50 else 260), label = "tbPress")
    AeroTooltipBox(label, modifier) {
        Box(
            Modifier
                .fillMaxSize()
                .selectable(selected, interaction, indication = null, role = Role.Tab, onClick = onClick)
                .semantics { contentDescription = label }
                .padding(horizontal = 4.dp)
                .drawBehind {
                    val strength = (sel * 0.8f + press).coerceAtMost(1.4f)
                    if (strength <= 0f) return@drawBehind
                    val corner = CornerRadius(4.dp.toPx())
                    drawRoundRect(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.32f * sel + 0.22f * press),
                                Color.White.copy(alpha = 0.10f * sel + 0.08f * press),
                            ),
                        ),
                        cornerRadius = corner,
                    )
                    clipRect {
                        drawCircle(
                            Brush.radialGradient(
                                listOf(colors.taskbarGlow.copy(alpha = (0.45f * sel + 0.55f * press).coerceAtMost(0.9f)), Color.Transparent),
                                center = Offset(size.width / 2, size.height),
                                radius = size.width * 0.7f,
                            ),
                            radius = size.width * 0.7f,
                            center = Offset(size.width / 2, size.height),
                        )
                    }
                    drawRoundRect(
                        Color.White.copy(alpha = (0.45f * sel + 0.4f * press).coerceAtMost(0.8f)),
                        cornerRadius = corner,
                        style = Stroke(density),
                    )
                    drawRoundRect(
                        Color.Black.copy(alpha = 0.35f * strength.coerceAtMost(1f)),
                        topLeft = Offset(-density, -density),
                        size = Size(size.width + 2 * density, size.height + 2 * density),
                        cornerRadius = CornerRadius(5.dp.toPx()),
                        style = Stroke(density),
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Image(icon, contentDescription = null, modifier = Modifier.size(iconSize))
        }
    }
}

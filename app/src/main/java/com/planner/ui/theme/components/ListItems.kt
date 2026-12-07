package com.planner.ui.theme.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.planner.ui.theme.AeroTheme

/**
 * Windows Explorer-style row: a pale blue gradient with a rounded blue border while pressed,
 * a stronger one when [selected]. [onLongPress] receives the touch point (for context menus).
 */
@Composable
fun ExplorerListItem(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onLongPress: ((Offset) -> Unit)? = null,
    longPressLabel: String? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = AeroTheme.colors
    var pressed by remember { mutableStateOf(false) }
    val currentClick by rememberUpdatedState(onClick)
    val currentLong by rememberUpdatedState(onLongPress)
    val pressAlpha by animateFloatAsState(if (pressed) 1f else 0f, tween(if (pressed) 50 else 220), label = "hover")
    val selAlpha by animateFloatAsState(if (selected) 1f else 0f, tween(160), label = "sel")
    Row(
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 44.dp)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                this.selected = selected
                onClick { currentClick(); true }
                if (onLongPress != null) onLongClick(longPressLabel) { currentLong?.invoke(Offset.Zero); true }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = { currentClick() },
                    onLongPress = { offset -> currentLong?.invoke(offset) },
                )
            }
            .drawBehind {
                val corner = 3.dp.toPx()
                drawSelection(colors.selectionTop, colors.selectionBottom, colors.selectionBorder, corner, selAlpha)
                if (selAlpha < 1f) {
                    drawSelection(colors.hoverTop, colors.hoverBottom, colors.hoverBorder, corner, pressAlpha * (1f - selAlpha))
                }
            }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** Control Panel style section: blue heading, a thin fading rule, then content. */
@Composable
fun GroupBox(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = AeroTheme.colors
    Column(modifier) {
        Text(title, style = AeroTheme.typography.heading, modifier = Modifier.semantics { heading() })
        Spacer(
            Modifier
                .padding(top = 4.dp, bottom = 8.dp)
                .fillMaxWidth()
                .height(1.dp)
                .drawBehind {
                    drawRect(Brush.horizontalGradient(listOf(colors.rule, colors.rule, colors.rule.copy(alpha = 0f))))
                },
        )
        content()
    }
}

/** A small uppercase-free label used inside forms. */
@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier, color: Color = AeroTheme.colors.text) {
    Text(text, style = AeroTheme.typography.body.copy(color = color), modifier = modifier.padding(bottom = 4.dp))
}

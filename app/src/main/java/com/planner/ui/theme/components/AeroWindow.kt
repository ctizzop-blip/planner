package com.planner.ui.theme.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.planner.R
import com.planner.ui.theme.AeroShapes
import com.planner.ui.theme.AeroTheme
import com.planner.ui.theme.glass.GlassBackground

private val FrameWidth = 6.dp

/**
 * An Aero window: glass frame and title bar, thin dark outer border, 1px inner white border,
 * soft drop shadow, and an opaque client area.
 *
 * @param fillHeight when true the client area expands to the window's height (screens, quadrants);
 *   false for content-sized windows such as dialogs.
 * @param highlighted draws a glowing border (e.g. drag-and-drop target).
 */
@Composable
fun AeroWindow(
    title: String,
    modifier: Modifier = Modifier,
    tint: Color = AeroTheme.colors.glassTint,
    icon: ImageVector? = null,
    onTitleClick: (() -> Unit)? = null,
    titleClickLabel: String? = null,
    onClose: (() -> Unit)? = null,
    highlighted: Boolean = false,
    fillHeight: Boolean = true,
    blurBackdrop: Boolean = true,
    shadowElevation: Dp = 10.dp,
    bodyColor: Color = AeroTheme.colors.windowBody,
    titleActions: @Composable RowScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = AeroTheme.colors
    val shape = AeroShapes.Window
    val density = LocalDensity.current
    val framePx = with(density) { FrameWidth.toPx() }
    var titleHeight by remember { mutableIntStateOf(0) }
    val glow by animateFloatAsState(if (highlighted) 1f else 0f, tween(180), label = "windowGlow")
    val compact = com.planner.ui.theme.LocalCompactHeight.current

    Box(
        modifier
            .drawBehind { drawOuterGlow(colors.focusGlow, 6.dp.toPx(), glow, spreadDp = 6f) }
            .shadow(shadowElevation, shape, clip = false)
            .clip(shape),
        propagateMinConstraints = true,
    ) {
        GlassBackground(
            tint = tint,
            modifier = Modifier.matchParentSize(),
            glossHeight = { titleHeight * 0.55f },
            blurBackdrop = blurBackdrop,
            cutout = { size ->
                if (titleHeight == 0) null
                else Rect(framePx, titleHeight.toFloat(), size.width - framePx, size.height - framePx)
            },
        )
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .onSizeChanged { titleHeight = it.height }
                    .then(
                        if (onTitleClick != null) {
                            Modifier.clickable(
                                onClickLabel = titleClickLabel,
                                role = Role.Button,
                                onClick = onTitleClick,
                            )
                        } else Modifier,
                    )
                    .heightIn(min = if (compact) 30.dp else 36.dp)
                    .padding(start = 10.dp, end = 6.dp, top = if (compact) 2.dp else 4.dp, bottom = if (compact) 2.dp else 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (icon != null) {
                    androidx.compose.foundation.Image(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    title,
                    style = AeroTheme.typography.windowTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                titleActions()
                if (onClose != null) {
                    Spacer(Modifier.width(4.dp))
                    CaptionCloseButton(onClose)
                }
            }
            Box(
                Modifier
                    .padding(start = FrameWidth, end = FrameWidth, bottom = FrameWidth)
                    .fillMaxWidth()
                    .then(if (fillHeight) Modifier.weight(1f) else Modifier)
                    .border(1.dp, colors.glassOuterBorder.copy(alpha = 0.6f))
                    .background(bodyColor)
                    .padding(1.dp),
                content = content,
            )
        }
        // Outer dark border + inner white border, drawn on top of everything.
        Spacer(
            Modifier
                .matchParentSize()
                .border(1.dp, if (highlighted) colors.focusGlow else colors.glassOuterBorder, shape)
                .padding(1.dp)
                .border(1.dp, colors.glassInnerBorder, RoundedCornerShape(5.dp)),
        )
    }
}

/** The ✕ caption button: subtle glass normally, red glossy when pressed. */
@Composable
fun CaptionCloseButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AeroTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val hot by animateFloatAsState(if (pressed) 1f else 0f, tween(if (pressed) 60 else 200), label = "closeHot")
    val idle = remember(colors) {
        colors.closeHot.copy(
            top1 = Color.White.copy(alpha = 0.45f), top2 = Color.White.copy(alpha = 0.25f),
            bottom1 = Color.White.copy(alpha = 0.10f), bottom2 = Color.White.copy(alpha = 0.18f),
            border = colors.glassOuterBorder, innerHighlight = Color.White.copy(alpha = 0.5f),
        )
    }
    Box(
        modifier
            .size(width = 48.dp, height = 28.dp)
            .clickable(interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 3.dp)
            .drawBehind {
                drawGlossBody(idle.lerpTo(colors.closeHot, hot), 3.dp.toPx())
                drawOuterGlow(colors.closeHot.bottom2, 3.dp.toPx(), hot)
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            com.planner.ui.theme.icons.AeroIcons.Close,
            contentDescription = stringResource(R.string.cd_close),
            tint = if (hot > 0.5f || colors.isDark) Color.White else Color(0xFF2A2A2A),
            modifier = Modifier.size(14.dp),
        )
    }
}

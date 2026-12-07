package com.planner.ui.theme.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.planner.ui.theme.AeroTheme

/** Which hot-tracking color a glossy button uses when pressed. */
enum class HotTrack { Blue, Orange }

/**
 * Glossy two-tone push button with Win7-style hot-tracking: pressing lights it blue (or orange),
 * focus adds a blue glow around the edge, and [isDefault] marks the dialog's default button.
 */
@Composable
fun GlossyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    hot: HotTrack = HotTrack.Blue,
    isDefault: Boolean = false,
    minHeight: Dp = 34.dp,
    minWidth: Dp = 0.dp,
    cornerRadius: Dp = 3.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
    onClickLabel: String? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = AeroTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val press = animateFloatAsState(if (pressed && enabled) 1f else 0f, tween(if (pressed) 50 else 220), label = "press")
    val glow = animateFloatAsState(
        when {
            !enabled -> 0f
            pressed || focused -> 1f
            isDefault -> 0.45f
            else -> 0f
        },
        tween(200),
        label = "glow",
    )
    val base = if (enabled) colors.buttonNormal else colors.buttonDisabled
    val hotColors = if (hot == HotTrack.Orange) colors.buttonHotOrange else colors.buttonHotBlue
    val glowColor = if (hot == HotTrack.Orange) hotColors.bottom2 else colors.focusGlow
    val textColor = base.text

    Row(
        modifier
            .defaultMinSize(minWidth = minWidth, minHeight = minHeight)
            .drawBehind {
                val corner = cornerRadius.toPx()
                drawOuterGlow(glowColor, corner, glow.value)
                val body = if (isDefault && enabled && press.value == 0f) {
                    base.copy(border = colors.accent)
                } else base.lerpTo(hotColors, press.value)
                drawGlossBody(body, corner)
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClickLabel = onClickLabel,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides textColor,
            LocalTextStyle provides AeroTheme.typography.body.copy(color = textColor),
        ) { content() }
    }
}

/** Convenience overload: a glossy button with a text label. */
@Composable
fun GlossyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isDefault: Boolean = false,
    hot: HotTrack = HotTrack.Blue,
    minWidth: Dp = 0.dp,
) {
    GlossyButton(onClick, modifier, enabled = enabled, hot = hot, isDefault = isDefault, minWidth = minWidth) {
        Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A Control Panel style hyperlink. */
@Composable
fun AeroLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val colors = AeroTheme.colors
    Text(
        text,
        style = AeroTheme.typography.body.copy(
            color = if (pressed) colors.heading else colors.link,
            textDecoration = if (pressed) androidx.compose.ui.text.style.TextDecoration.Underline else null,
        ),
        modifier = modifier
            .clickable(interaction, indication = null, role = Role.Button, onClick = onClick)
            .defaultMinSize(minHeight = 40.dp)
            .padding(vertical = 10.dp),
    )
}

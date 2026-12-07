package com.planner.ui.theme.interaction

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * App-wide replacement for Material ripples: on touch-down, a soft blue-white glow fades in
 * over the pressed element (Aero "hot-tracking"), and fades out on release.
 */
class GlowIndication(private val glow: Color) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        GlowNode(interactionSource, glow)

    override fun equals(other: Any?) = other is GlowIndication && other.glow == glow
    override fun hashCode() = glow.hashCode()
}

private class GlowNode(
    private val interactionSource: InteractionSource,
    private val glow: Color,
) : Modifier.Node(), DrawModifierNode {
    private val alpha = Animatable(0f)

    override fun onAttach() {
        coroutineScope.launch {
            var pressed = 0
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> pressed++
                    is PressInteraction.Release, is PressInteraction.Cancel -> pressed = (pressed - 1).coerceAtLeast(0)
                }
                val target = if (pressed > 0) 1f else 0f
                launch { alpha.animateTo(target, tween(if (target > 0f) 60 else 240)) }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val a = alpha.value
        if (a > 0f) {
            drawRoundRect(
                Brush.verticalGradient(listOf(glow.copy(alpha = 0.35f * a), glow.copy(alpha = 0.15f * a))),
                cornerRadius = CornerRadius(3.dp.toPx()),
            )
        }
    }
}

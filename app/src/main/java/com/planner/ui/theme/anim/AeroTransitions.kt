package com.planner.ui.theme.anim

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut

/** Aero-like window transitions: windows grow slightly and fade in; shrink and fade out. */
object AeroTransitions {
    val windowEnter: EnterTransition =
        fadeIn(tween(200, easing = FastOutSlowInEasing)) +
            scaleIn(tween(240, easing = FastOutSlowInEasing), initialScale = 0.93f)

    val windowExit: ExitTransition =
        fadeOut(tween(140)) + scaleOut(tween(160), targetScale = 0.96f)
}

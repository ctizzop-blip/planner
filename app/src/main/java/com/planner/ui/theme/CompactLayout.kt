package com.planner.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * True when the app window is short: a square display, a landscape phone or a small split
 * screen. Window chrome tightens, toolbars move into title bars and the taskbar docks on the side.
 */
val LocalCompactHeight = staticCompositionLocalOf { false }

object CompactLayout {
    /** Below this window height (dp) the compact layout is used. */
    const val SHORT_HEIGHT_DP = 520f

    /** Short windows that are about as wide as they are tall, or wider. */
    fun isCompact(widthDp: Float, heightDp: Float): Boolean =
        heightDp < SHORT_HEIGHT_DP && widthDp >= heightDp * 0.8f
}

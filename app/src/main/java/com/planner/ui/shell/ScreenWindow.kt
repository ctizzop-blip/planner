package com.planner.ui.shell

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.planner.ui.theme.components.AeroWindow

/** Every top-level screen lives in one Aero window floating on the desktop. */
@Composable
fun ScreenWindow(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tint: androidx.compose.ui.graphics.Color? = null,
    onClose: (() -> Unit)? = null,
    titleActions: @Composable RowScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    AeroWindow(
        title = title,
        icon = icon,
        tint = tint ?: com.planner.ui.theme.AeroTheme.colors.glassTint,
        onClose = onClose,
        titleActions = titleActions,
        modifier = modifier.fillMaxSize().padding(if (com.planner.ui.theme.LocalCompactHeight.current) 4.dp else 8.dp),
        content = content,
    )
}

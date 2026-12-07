package com.planner.ui.theme.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.planner.ui.theme.AeroTheme
import kotlinx.coroutines.launch

data class DialogButton(
    val text: String,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val isDefault: Boolean = false,
)

/**
 * A dialog styled as a small Aero window: glass title bar with ✕, white body, and a gray
 * button strip with right-aligned buttons. Opens and closes with a fade + scale.
 * Every button closes the dialog (after the close animation) and then runs its action.
 */
@Composable
fun AeroDialog(
    title: String,
    onDismissRequest: () -> Unit,
    buttons: List<DialogButton>,
    modifier: Modifier = Modifier,
    tint: Color = AeroTheme.colors.glassTint,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = AeroTheme.colors
    val scope = rememberCoroutineScope()
    val appear = remember { Animatable(0f) }
    var closing by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appear.animateTo(1f, tween(200, easing = FastOutSlowInEasing)) }
    fun closeThen(action: () -> Unit) {
        if (closing) return
        closing = true
        scope.launch {
            appear.animateTo(0f, tween(130))
            action()
        }
    }
    Dialog(
        onDismissRequest = { closeThen(onDismissRequest) },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        AeroWindow(
            title = title,
            tint = tint,
            onClose = { closeThen(onDismissRequest) },
            fillHeight = false,
            bodyColor = colors.contentPane,
            modifier = modifier
                .padding(if (com.planner.ui.theme.LocalCompactHeight.current) 8.dp else 20.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = appear.value
                    val s = 0.92f + 0.08f * appear.value
                    scaleX = s
                    scaleY = s
                },
        ) {
            Column {
                Column(
                    Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    content = content,
                )
                Spacer(Modifier.fillMaxWidth().height(1.dp).background(colors.dialogStripBorder))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(colors.dialogStrip)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, androidx.compose.ui.Alignment.End),
                ) {
                    buttons.forEach { b ->
                        GlossyButton(
                            text = b.text,
                            onClick = { closeThen(b.onClick) },
                            enabled = b.enabled,
                            isDefault = b.isDefault,
                            minWidth = 88.dp,
                        )
                    }
                }
            }
        }
    }
}

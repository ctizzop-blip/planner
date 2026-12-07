package com.planner.feature.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.planner.R
import com.planner.ui.shell.ScreenWindow
import com.planner.ui.theme.AeroTheme
import com.planner.ui.theme.QuadrantHues
import com.planner.ui.theme.components.AeroCheckbox
import com.planner.ui.theme.components.AeroComboBox
import com.planner.ui.theme.components.AeroContextMenu
import com.planner.ui.theme.components.AeroDialog
import com.planner.ui.theme.components.AeroInfoBar
import com.planner.ui.theme.components.AeroRadioButton
import com.planner.ui.theme.components.AeroSlider
import com.planner.ui.theme.components.AeroSpinner
import com.planner.ui.theme.components.AeroTabControl
import com.planner.ui.theme.components.AeroTextField
import com.planner.ui.theme.components.AeroTimeSpinner
import com.planner.ui.theme.components.AeroTooltipBox
import com.planner.ui.theme.components.AeroWindow
import com.planner.ui.theme.components.DialogButton
import com.planner.ui.theme.components.ExplorerListItem
import com.planner.ui.theme.components.GlossyButton
import com.planner.ui.theme.components.GlossyProgressBar
import com.planner.ui.theme.components.GroupBox
import com.planner.ui.theme.components.HotTrack
import com.planner.ui.theme.components.MenuEntry
import com.planner.ui.theme.components.NotificationBalloon
import com.planner.ui.theme.icons.AeroIcons
import java.time.LocalTime

/** A live showcase of every design-system component, for checking the look on a device. */
@Composable
fun ComponentGalleryScreen(onClose: () -> Unit) {
    ScreenWindow(title = stringResource(R.string.gallery_title), onClose = onClose) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            ButtonsSection()
            ChoicesSection()
            InputsSection()
            ListSection()
            WindowsSection()
            FeedbackSection()
        }
    }
}

@Composable
private fun ButtonsSection() {
    GroupBox(stringResource(R.string.gallery_buttons)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GlossyButton(stringResource(R.string.gallery_normal), onClick = {})
            GlossyButton(stringResource(R.string.ok), onClick = {}, isDefault = true, minWidth = 88.dp)
            GlossyButton(stringResource(R.string.gallery_orange), onClick = {}, hot = HotTrack.Orange)
            GlossyButton(stringResource(R.string.gallery_disabled), onClick = {}, enabled = false)
            AeroTooltipBox(stringResource(R.string.gallery_tooltip_text)) {
                GlossyButton(stringResource(R.string.gallery_tooltip), onClick = {})
            }
        }
    }
}

@Composable
private fun ChoicesSection() {
    var a by remember { mutableStateOf(true) }
    var b by remember { mutableStateOf(false) }
    var radio by remember { mutableIntStateOf(0) }
    var slider by remember { mutableFloatStateOf(0.4f) }
    GroupBox(stringResource(R.string.gallery_choices)) {
        AeroCheckbox(a, { a = it }, label = stringResource(R.string.gallery_option_a))
        AeroCheckbox(b, { b = it }, label = stringResource(R.string.gallery_option_b))
        AeroCheckbox(true, {}, label = stringResource(R.string.gallery_disabled), enabled = false)
        listOf(R.string.gallery_radio_1, R.string.gallery_radio_2, R.string.gallery_radio_3).forEachIndexed { i, res ->
            AeroRadioButton(radio == i, { radio = i }, stringResource(res))
        }
        AeroSlider(slider, { slider = it }, steps = 9, contentDescription = stringResource(R.string.gallery_slider))
    }
}

@Composable
private fun InputsSection() {
    var number by remember { mutableIntStateOf(15) }
    var time by remember { mutableStateOf(LocalTime.of(9, 30)) }
    val text = rememberTextFieldState()
    val options = listOf(R.string.gallery_radio_1, R.string.gallery_radio_2, R.string.gallery_radio_3).map { stringResource(it) }
    var combo by remember { mutableStateOf(options.first()) }
    var tab by remember { mutableIntStateOf(0) }
    GroupBox(stringResource(R.string.gallery_inputs)) {
        AeroTextField(text, placeholder = stringResource(R.string.gallery_type_here), modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            AeroSpinner(number, { number = it }, 0..120, contentDescription = stringResource(R.string.gallery_number))
            Spacer(Modifier.width(16.dp))
            AeroTimeSpinner(time, { time = it })
        }
        Spacer(Modifier.height(8.dp))
        AeroComboBox(options, combo, { combo = it }, { it }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        val tabs = listOf(R.string.gallery_tab_general, R.string.gallery_tab_details, R.string.gallery_tab_more).map { stringResource(it) }
        AeroTabControl(tabs, tab, { tab = it }) { Text(tabs[tab]) }
    }
}

@Composable
private fun ListSection() {
    val items = remember { mutableStateListOf(false, true, false) }
    var selected by remember { mutableIntStateOf(1) }
    var menuFor by remember { mutableIntStateOf(-1) }
    var menuOffset by remember { mutableStateOf(IntOffset.Zero) }
    val labels = listOf(R.string.gallery_item_1, R.string.gallery_item_2, R.string.gallery_item_3).map { stringResource(it) }
    val moveTo = listOf(R.string.quadrant_do, R.string.quadrant_schedule, R.string.quadrant_delegate, R.string.quadrant_eliminate)
        .map { MenuEntry.Item(stringResource(it)) }
    GroupBox(stringResource(R.string.gallery_list)) {
        Text(stringResource(R.string.gallery_list_hint), style = AeroTheme.typography.small)
        labels.forEachIndexed { i, label ->
            Box {
                ExplorerListItem(
                    onClick = { selected = i },
                    selected = selected == i,
                    onLongPress = { menuOffset = IntOffset(it.x.toInt(), it.y.toInt()); menuFor = i },
                    longPressLabel = stringResource(R.string.cd_open_menu),
                ) {
                    AeroCheckbox(items[i], { items[i] = it })
                    Text(label)
                }
                AeroContextMenu(
                    expanded = menuFor == i,
                    onDismissRequest = { menuFor = -1 },
                    offset = menuOffset,
                    entries = listOf(
                        MenuEntry.Item(stringResource(R.string.menu_complete), { items[i] = true }, AeroIcons.Check),
                        MenuEntry.Item(stringResource(R.string.menu_edit), icon = AeroIcons.Edit),
                        MenuEntry.Item(stringResource(R.string.menu_move_to), submenu = moveTo),
                        MenuEntry.Separator,
                        MenuEntry.Item(stringResource(R.string.menu_delete), icon = AeroIcons.Delete),
                    ),
                )
            }
        }
    }
}

@Composable
private fun WindowsSection() {
    var showDialog by remember { mutableStateOf(false) }
    var highlighted by remember { mutableStateOf(false) }
    GroupBox(stringResource(R.string.gallery_windows)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                R.string.quadrant_do to QuadrantHues.Do,
                R.string.quadrant_schedule to QuadrantHues.Schedule,
            ).forEach { (title, hue) ->
                AeroWindow(
                    title = stringResource(title),
                    tint = AeroTheme.colors.glassFor(hue),
                    fillHeight = false,
                    highlighted = highlighted,
                    shadowElevation = 4.dp,
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.gallery_window_body), Modifier.padding(8.dp)) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
            listOf(
                R.string.quadrant_delegate to QuadrantHues.Delegate,
                R.string.quadrant_eliminate to QuadrantHues.Eliminate,
            ).forEach { (title, hue) ->
                AeroWindow(
                    title = stringResource(title),
                    tint = AeroTheme.colors.glassFor(hue),
                    fillHeight = false,
                    shadowElevation = 4.dp,
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.gallery_window_body), Modifier.padding(8.dp)) }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlossyButton(stringResource(R.string.gallery_open_dialog), onClick = { showDialog = true })
            GlossyButton(stringResource(R.string.gallery_toggle_glow), onClick = { highlighted = !highlighted })
        }
    }
    if (showDialog) {
        AeroDialog(
            title = stringResource(R.string.gallery_dialog_title),
            onDismissRequest = { showDialog = false },
            buttons = listOf(
                DialogButton(stringResource(R.string.ok), { showDialog = false }, isDefault = true),
                DialogButton(stringResource(R.string.cancel), { showDialog = false }),
            ),
        ) {
            Text(stringResource(R.string.gallery_dialog_body))
        }
    }
}

@Composable
private fun FeedbackSection() {
    var balloon by remember { mutableStateOf(false) }
    var infoBar by remember { mutableStateOf(true) }
    val transition = rememberInfiniteTransition(label = "demoProgress")
    val progress by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart), label = "p")
    GroupBox(stringResource(R.string.gallery_feedback)) {
        GlossyProgressBar(progress)
        Spacer(Modifier.height(8.dp))
        GlossyProgressBar(null)
        Spacer(Modifier.height(12.dp))
        GlossyButton(stringResource(R.string.gallery_show_balloon), onClick = { balloon = !balloon })
        AnimatedVisibility(balloon, enter = fadeIn(), exit = fadeOut()) {
            NotificationBalloon(
                title = stringResource(R.string.gallery_balloon_title),
                message = stringResource(R.string.gallery_balloon_body),
                onClick = { balloon = false },
                onClose = { balloon = false },
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
        if (infoBar) {
            AeroInfoBar(
                message = stringResource(R.string.gallery_info_bar),
                actionLabel = stringResource(R.string.undo),
                onAction = { infoBar = false },
                onDismiss = { infoBar = false },
            )
        } else {
            GlossyButton(stringResource(R.string.gallery_show_info_bar), onClick = { infoBar = true })
        }
    }
}

package com.planner.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.planner.R
import com.planner.domain.calendar.EventColors
import com.planner.domain.calendar.ReminderTimes
import com.planner.domain.calendar.Repeat
import com.planner.domain.tasks.Task
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.planner.ui.shell.ScreenWindow
import com.planner.ui.theme.AeroTheme
import com.planner.ui.theme.components.AeroCheckbox
import com.planner.ui.theme.components.AeroComboBox
import com.planner.ui.theme.components.AeroContextMenu
import com.planner.ui.theme.components.AeroDateField
import com.planner.ui.theme.components.AeroDialog
import com.planner.ui.theme.components.AeroSpinner
import com.planner.ui.theme.components.AeroTextField
import com.planner.ui.theme.components.AeroTimeSpinner
import com.planner.ui.theme.components.DialogButton
import com.planner.ui.theme.components.FieldLabel
import com.planner.ui.theme.components.GlossyButton
import com.planner.ui.theme.components.MenuEntry
import com.planner.ui.theme.icons.AeroIcons
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

object EditorTags {
    const val TITLE = "event_title"
    const val OK = "event_ok"
    const val DELETE = "event_delete"
    const val ADD_REMINDER = "event_add_reminder"
    const val END_ERROR = "event_end_error"
}

@Composable
fun EventEditorScreen(
    onClose: () -> Unit,
    onOpenTask: (Task) -> Unit,
    viewModel: EventEditorViewModel = hiltViewModel(),
) {
    LaunchedEffect(viewModel.finished, viewModel.missing) { if (viewModel.finished || viewModel.missing) onClose() }
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val draft = viewModel.draft ?: return
    EventEditorContent(
        draft = draft,
        firstDayOfWeek = viewModel.firstDayOfWeek,
        today = viewModel.today(),
        onSave = viewModel::save,
        onDelete = viewModel::delete,
        onCancel = onClose,
        tasks = tasks,
        eventId = viewModel.eventId,
        linkCallbacks = TaskLinkCallbacks(
            createTask = viewModel::createTaskAndLink,
            setTaskCompleted = viewModel::setTaskCompleted,
            openTask = onOpenTask,
        ),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EventEditorContent(
    draft: EventDraft,
    firstDayOfWeek: DayOfWeek,
    today: LocalDate,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onCancel: () -> Unit,
    tasks: List<Task> = emptyList(),
    eventId: Long = 0L,
    linkCallbacks: TaskLinkCallbacks = TaskLinkCallbacks(),
) {
    val colors = AeroTheme.colors
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    ScreenWindow(
        title = stringResource(if (draft.isNew) R.string.event_new else R.string.event_edit),
        icon = AeroIcons.Calendar,
        tint = colors.glassFor(Color(draft.color)),
        onClose = onCancel,
    ) {
        Column(Modifier.fillMaxSize().imePadding()) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .background(colors.contentPane)
                    .padding(16.dp),
            ) {
                FieldLabel(stringResource(R.string.event_field_title))
                AeroTextField(draft.title, Modifier.fillMaxWidth().testTag(EditorTags.TITLE), contentDescription = stringResource(R.string.event_field_title))
                Spacer(Modifier.height(12.dp))
                FieldLabel(stringResource(R.string.event_field_location))
                AeroTextField(draft.location, Modifier.fillMaxWidth(), contentDescription = stringResource(R.string.event_field_location))
                Spacer(Modifier.height(12.dp))
                AeroCheckbox(draft.allDay, { draft.allDay = it }, label = stringResource(R.string.event_field_all_day))
                Spacer(Modifier.height(8.dp))
                DateTimeRow(
                    label = stringResource(R.string.event_field_start),
                    date = draft.startDate,
                    onDate = { draft.moveStart(date = it) },
                    time = draft.startTime,
                    onTime = { draft.moveStart(time = it) },
                    showTime = !draft.allDay,
                    today = today,
                    firstDayOfWeek = firstDayOfWeek,
                )
                Spacer(Modifier.height(8.dp))
                DateTimeRow(
                    label = stringResource(R.string.event_field_end),
                    date = draft.endDate,
                    onDate = { draft.endDate = it },
                    time = draft.endTime,
                    onTime = { draft.endTime = it },
                    showTime = !draft.allDay,
                    today = today,
                    firstDayOfWeek = firstDayOfWeek,
                )
                if (draft.time == null) {
                    Text(
                        stringResource(R.string.event_error_end_before_start),
                        color = if (colors.isDark) Color(0xFFFF8A80) else Color(0xFFC0281E),
                        style = AeroTheme.typography.small,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite }
                            .testTag(EditorTags.END_ERROR),
                    )
                }
                if (!draft.allDay && draft.zone != ZoneId.systemDefault()) {
                    Text(
                        stringResource(R.string.event_times_in_zone, draft.zone.id),
                        color = colors.textSecondary,
                        style = AeroTheme.typography.small,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                Spacer(Modifier.height(12.dp))
                FieldLabel(stringResource(R.string.event_field_repeat))
                val repeatLabels = Repeat.entries.associateWith { stringResource(it.labelRes) }
                AeroComboBox(
                    items = Repeat.entries,
                    selected = draft.repeat,
                    onSelect = { draft.repeat = it },
                    itemLabel = { repeatLabels.getValue(it) },
                    contentDescription = stringResource(R.string.event_field_repeat),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                FieldLabel(stringResource(R.string.event_field_color))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    EventColors.ALL.forEachIndexed { i, c -> ColorChoice(c, stringResource(EventColorNames[i]), draft.color == c) { draft.color = c } }
                }
                Spacer(Modifier.height(12.dp))
                FieldLabel(stringResource(R.string.event_field_reminders))
                RemindersEditor(draft)
                Spacer(Modifier.height(12.dp))
                FieldLabel(stringResource(R.string.event_field_linked_task))
                LinkedTaskSection(draft, eventId, tasks, firstDayOfWeek, linkCallbacks)
                Spacer(Modifier.height(12.dp))
                FieldLabel(stringResource(R.string.event_field_notes))
                AeroTextField(draft.notes, Modifier.fillMaxWidth(), singleLine = false, minLines = 3, contentDescription = stringResource(R.string.event_field_notes))
            }
            ButtonStrip(
                isNew = draft.isNew,
                okEnabled = draft.isValid,
                onOk = onSave,
                onCancel = onCancel,
                onDelete = { confirmDelete = true },
            )
        }
    }
    if (confirmDelete) {
        AeroDialog(
            title = stringResource(R.string.event_delete_title),
            onDismissRequest = { confirmDelete = false },
            buttons = listOf(
                DialogButton(stringResource(R.string.menu_delete), { confirmDelete = false; onDelete() }, isDefault = true),
                DialogButton(stringResource(R.string.cancel), { confirmDelete = false }),
            ),
        ) {
            Text(stringResource(R.string.event_delete_message, draft.title.text.toString().ifBlank { stringResource(R.string.event_untitled) }))
        }
    }
}

@Composable
private fun DateTimeRow(
    label: String,
    date: LocalDate,
    onDate: (LocalDate) -> Unit,
    time: java.time.LocalTime,
    onTime: (java.time.LocalTime) -> Unit,
    showTime: Boolean,
    today: LocalDate,
    firstDayOfWeek: DayOfWeek,
) {
    FieldLabel(label)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        AeroDateField(date, onDate, today, firstDayOfWeek, Modifier.width(190.dp), contentDescription = label)
        if (showTime) AeroTimeSpinner(time, onTime)
    }
}

@Composable
private fun ColorChoice(color: Int, name: String, selected: Boolean, onClick: () -> Unit) {
    val colors = AeroTheme.colors
    Box(
        Modifier
            .size(40.dp)
            .drawBehind {
                if (selected) drawCircle(colors.accent, radius = size.minDimension / 2 - density, style = Stroke(2.5f * density))
                drawCircle(Color(color), radius = size.minDimension / 2 - 6 * density)
                drawCircle(Color.White.copy(alpha = 0.45f), radius = size.minDimension / 4, center = Offset(size.width / 2, size.height * 0.38f))
                drawCircle(Color.Black.copy(alpha = 0.3f), radius = size.minDimension / 2 - 6 * density, style = Stroke(density))
            }
            .clip(androidx.compose.foundation.shape.CircleShape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics {
                contentDescription = name
                this.selected = selected
            },
    )
}

@Composable
private fun RemindersEditor(draft: EventDraft) {
    val context = LocalContext.current
    val colors = AeroTheme.colors
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    var customOpen by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        if (draft.reminders.isEmpty()) {
            Text(stringResource(R.string.reminder_none), color = colors.textSecondary, modifier = Modifier.padding(vertical = 4.dp))
        }
        draft.reminders.toList().forEach { m ->
            val label = reminderLabel(context, m)
            Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(AeroIcons.Bell, null, Modifier.size(16.dp), tint = Color.Unspecified)
                Spacer(Modifier.width(8.dp))
                Text(label, modifier = Modifier.weight(1f))
                val removeLabel = stringResource(R.string.cd_remove_reminder, label)
                Box(
                    Modifier
                        .size(40.dp)
                        .clickable(role = Role.Button) { draft.reminders.remove(m) }
                        .semantics { contentDescription = removeLabel },
                    contentAlignment = Alignment.Center,
                ) { Icon(AeroIcons.Close, null, Modifier.size(12.dp), tint = colors.textSecondary) }
            }
        }
        Box {
            GlossyButton(onClick = { menuOpen = true }, modifier = Modifier.testTag(EditorTags.ADD_REMINDER)) {
                Icon(AeroIcons.Plus, null, Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.reminder_add))
            }
            val presets = ReminderTimes.PRESETS.filter { it !in draft.reminders }.map { m ->
                MenuEntry.Item(reminderLabel(context, m), onClick = { draft.addReminder(m) })
            }
            AeroContextMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                entries = presets + MenuEntry.Separator + MenuEntry.Item(stringResource(R.string.reminder_custom), onClick = { customOpen = true }),
            )
        }
    }
    if (customOpen) CustomReminderDialog(onDone = { draft.addReminder(it); customOpen = false }, onDismiss = { customOpen = false })
}

private enum class ReminderUnit(val minutes: Int, val label: Int) {
    MINUTES(1, R.string.unit_minutes), HOURS(60, R.string.unit_hours), DAYS(1440, R.string.unit_days), WEEKS(10080, R.string.unit_weeks)
}

@Composable
private fun CustomReminderDialog(onDone: (Int) -> Unit, onDismiss: () -> Unit) {
    var amount by rememberSaveable { mutableIntStateOf(10) }
    var unit by rememberSaveable { mutableStateOf(ReminderUnit.MINUTES) }
    AeroDialog(
        title = stringResource(R.string.reminder_custom_title),
        onDismissRequest = onDismiss,
        buttons = listOf(
            DialogButton(stringResource(R.string.ok), { onDone(amount * unit.minutes) }, isDefault = true),
            DialogButton(stringResource(R.string.cancel), onDismiss),
        ),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AeroSpinner(amount, { amount = it }, 1..999, contentDescription = stringResource(R.string.reminder_custom_amount))
            val labels = ReminderUnit.entries.associateWith { stringResource(it.label) }
            AeroComboBox(
                items = ReminderUnit.entries,
                selected = unit,
                onSelect = { unit = it },
                itemLabel = { labels.getValue(it) },
                contentDescription = stringResource(R.string.reminder_custom_unit),
                modifier = Modifier.width(140.dp),
            )
        }
        Text(stringResource(R.string.reminder_custom_before), modifier = Modifier.padding(top = 8.dp))
    }
}

/** Gray strip like a dialog's: Delete on the left, OK / Cancel on the right. */
@Composable
private fun ButtonStrip(isNew: Boolean, okEnabled: Boolean, onOk: () -> Unit, onCancel: () -> Unit, onDelete: () -> Unit) {
    val colors = AeroTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .drawBehind { drawLine(colors.dialogStripBorder, Offset(0f, 0f), Offset(size.width, 0f), density) }
            .background(colors.dialogStrip)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!isNew) GlossyButton(stringResource(R.string.menu_delete), onDelete, Modifier.testTag(EditorTags.DELETE))
        Spacer(Modifier.weight(1f))
        GlossyButton(stringResource(R.string.ok), onOk, Modifier.testTag(EditorTags.OK), enabled = okEnabled, isDefault = true, minWidth = 88.dp)
        GlossyButton(stringResource(R.string.cancel), onCancel, minWidth = 88.dp)
    }
}

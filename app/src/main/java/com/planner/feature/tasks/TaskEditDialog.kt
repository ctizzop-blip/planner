package com.planner.feature.tasks

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.planner.R
import com.planner.domain.tasks.Due
import com.planner.domain.tasks.Quadrant
import com.planner.domain.tasks.Task
import com.planner.ui.theme.AeroTheme
import com.planner.ui.theme.components.AeroCheckbox
import com.planner.ui.theme.components.AeroComboBox
import com.planner.ui.theme.components.AeroDateField
import com.planner.ui.theme.components.AeroDialog
import com.planner.ui.theme.components.AeroTextField
import com.planner.ui.theme.components.AeroTimeSpinner
import com.planner.ui.theme.components.DialogButton
import com.planner.ui.theme.components.FieldLabel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** Editable copy of a task while the dialog is open. */
@Stable
class TaskDraft(private val original: Task?, defaultQuadrant: Quadrant, zone: ZoneId) {
    val title = TextFieldState(original?.title.orEmpty())
    val notes = TextFieldState(original?.notes.orEmpty())
    val delegatedTo = TextFieldState(original?.delegatedTo.orEmpty())
    var quadrant by mutableStateOf(original?.quadrant ?: defaultQuadrant)
    var hasDue by mutableStateOf(original?.due != null)
    var hasTime by mutableStateOf(original?.due?.hasTime ?: false)
    var date: LocalDate by mutableStateOf(original?.due?.let { it.at.atZone(it.zone).toLocalDate() } ?: LocalDate.now(zone))
    var time: LocalTime by mutableStateOf(
        original?.due?.takeIf { it.hasTime }?.let { it.at.atZone(it.zone).toLocalTime() } ?: LocalTime.of(9, 0),
    )
    var completed by mutableStateOf(original?.completed ?: false)

    /** A task with id 0 is a prefilled new task (e.g. created from an event). */
    val isNew get() = original == null || original.id == 0L
    val isValid get() = title.text.isNotBlank()

    /**
     * Builds the task. Date-only dues are stored at the start of that day in [zone]; timed dues
     * resolve the local time in [zone] (ZonedDateTime picks the later offset in a DST overlap and
     * shifts forward across a gap).
     */
    fun toTask(zone: ZoneId): Task {
        val due = if (!hasDue) null else {
            val zdt = if (hasTime) ZonedDateTime.of(date, time, zone) else date.atStartOfDay(zone)
            Due(zdt.toInstant(), zone, hasTime)
        }
        val base = original ?: Task(title = "", quadrant = quadrant)
        return base.copy(
            title = title.text.toString().trim(),
            notes = notes.text.toString().trim(),
            quadrant = quadrant,
            due = due,
            delegatedTo = delegatedTo.text.toString().trim().ifEmpty { null },
            completed = completed,
        )
    }
}

@Composable
fun TaskEditDialog(
    task: Task?,
    defaultQuadrant: Quadrant,
    firstDayOfWeek: DayOfWeek,
    onSave: (Task) -> Unit,
    onDismiss: () -> Unit,
) {
    val zone = remember { ZoneId.systemDefault() }
    val draft = remember(task?.id) { TaskDraft(task, defaultQuadrant, zone) }
    val quadrantLabels = Quadrant.entries.associateWith {
        stringResource(it.titleRes) + " — " + stringResource(it.subtitleRes)
    }
    AeroDialog(
        title = stringResource(if (draft.isNew) R.string.task_new else R.string.task_edit),
        tint = AeroTheme.colors.glassFor(draft.quadrant.hue),
        onDismissRequest = onDismiss,
        buttons = listOf(
            DialogButton(stringResource(R.string.ok), { onSave(draft.toTask(zone)) }, enabled = draft.isValid, isDefault = true),
            DialogButton(stringResource(R.string.cancel), onDismiss),
        ),
    ) {
        FieldLabel(stringResource(R.string.task_field_title))
        AeroTextField(draft.title, Modifier.fillMaxWidth(), contentDescription = stringResource(R.string.task_field_title))
        Spacer(Modifier.height(12.dp))
        FieldLabel(stringResource(R.string.task_field_quadrant))
        AeroComboBox(
            items = Quadrant.entries,
            selected = draft.quadrant,
            onSelect = { draft.quadrant = it },
            itemLabel = { quadrantLabels.getValue(it) },
            contentDescription = stringResource(R.string.task_field_quadrant),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        AeroCheckbox(draft.hasDue, { draft.hasDue = it }, label = stringResource(R.string.task_field_due))
        if (draft.hasDue) {
            AeroDateField(
                date = draft.date,
                onDateChange = { draft.date = it },
                today = LocalDate.now(zone),
                firstDayOfWeek = firstDayOfWeek,
                contentDescription = stringResource(R.string.task_field_due_date),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                AeroCheckbox(draft.hasTime, { draft.hasTime = it }, label = stringResource(R.string.task_field_due_time))
                if (draft.hasTime) {
                    Spacer(Modifier.width(12.dp))
                    AeroTimeSpinner(draft.time, { draft.time = it })
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        FieldLabel(stringResource(R.string.task_field_delegated))
        AeroTextField(
            draft.delegatedTo,
            Modifier.fillMaxWidth(),
            placeholder = stringResource(R.string.task_field_delegated_hint),
            contentDescription = stringResource(R.string.task_field_delegated),
        )
        Spacer(Modifier.height(12.dp))
        FieldLabel(stringResource(R.string.task_field_notes))
        AeroTextField(
            draft.notes,
            Modifier.fillMaxWidth(),
            singleLine = false,
            minLines = 3,
            contentDescription = stringResource(R.string.task_field_notes),
        )
        if (!draft.isNew) {
            Spacer(Modifier.height(8.dp))
            AeroCheckbox(draft.completed, { draft.completed = it }, label = stringResource(R.string.task_field_completed))
        }
    }
}

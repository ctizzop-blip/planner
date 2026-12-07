package com.planner.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.planner.R
import com.planner.domain.calendar.EventTime
import com.planner.domain.tasks.Due
import com.planner.domain.tasks.Quadrant
import com.planner.domain.tasks.Task
import com.planner.domain.tasks.TaskDisplayOrder
import com.planner.feature.tasks.TaskEditDialog
import com.planner.feature.tasks.hue
import com.planner.feature.tasks.titleRes
import com.planner.ui.theme.AeroShapes
import com.planner.ui.theme.AeroTheme
import com.planner.ui.theme.components.AeroCheckbox
import com.planner.ui.theme.components.AeroContextMenu
import com.planner.ui.theme.components.AeroDialog
import com.planner.ui.theme.components.AeroLink
import com.planner.ui.theme.components.DialogButton
import com.planner.ui.theme.components.ExplorerListItem
import com.planner.ui.theme.components.GlossyButton
import com.planner.ui.theme.components.MenuEntry
import com.planner.ui.theme.icons.AeroIcons
import java.time.DayOfWeek

object LinkTags {
    const val LINK_TASK = "event_link_task"
    const val LINKED_TASK = "event_linked_task"
    const val UNLINK = "event_unlink_task"
    const val PICKER = "task_picker"
    fun pick(taskId: Long) = "pick_task_$taskId"
}

/** What the event editor needs to show and change the linked task. */
class TaskLinkCallbacks(
    val createTask: (Task) -> Unit = {},
    val setTaskCompleted: (Task, Boolean) -> Unit = { _, _ -> },
    val openTask: (Task) -> Unit = {},
)

/** A new task prefilled from the event being edited: Schedule quadrant, due at the event's start. */
fun EventDraft.taskPrefill(): Task {
    val t = time
    val due = when {
        t is EventTime.Timed -> Due(t.start, zone, hasTime = true)
        else -> Due(startDate.atStartOfDay(zone).toInstant(), zone, hasTime = false)
    }
    return Task(
        title = title.text.toString().trim(),
        notes = notes.text.toString().trim(),
        quadrant = Quadrant.SCHEDULE,
        due = due,
    )
}

@Composable
fun LinkedTaskSection(
    draft: EventDraft,
    eventId: Long,
    tasks: List<Task>,
    firstDayOfWeek: DayOfWeek,
    callbacks: TaskLinkCallbacks,
) {
    val colors = AeroTheme.colors
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var creating by rememberSaveable { mutableStateOf(false) }
    val linked = draft.linkedTaskId?.let { id -> tasks.firstOrNull { it.id == id } }

    if (linked != null) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 44.dp).testTag(LinkTags.LINKED_TASK),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AeroCheckbox(linked.completed, { callbacks.setTaskCompleted(linked, it) })
            Icon(AeroIcons.Link, stringResource(R.string.cd_linked_task), Modifier.size(16.dp), tint = colors.accent)
            Spacer(Modifier.width(6.dp))
            Text(
                linked.title,
                style = AeroTheme.typography.body.copy(textDecoration = if (linked.completed) TextDecoration.LineThrough else null),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .clip(AeroShapes.Control)
                    .clickable(role = Role.Button, onClickLabel = stringResource(R.string.cd_open_linked_task)) { callbacks.openTask(linked) }
                    .padding(vertical = 8.dp),
            )
            AeroLink(stringResource(R.string.link_unlink), { draft.linkedTaskId = null }, Modifier.testTag(LinkTags.UNLINK))
        }
        return
    }

    Box {
        GlossyButton(onClick = { menuOpen = true }, modifier = Modifier.testTag(LinkTags.LINK_TASK)) {
            Icon(AeroIcons.Link, null, Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.link_task))
        }
        AeroContextMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            entries = listOf(
                MenuEntry.Item(stringResource(R.string.link_task_existing), onClick = { picking = true }),
                MenuEntry.Item(stringResource(R.string.link_task_new), onClick = { creating = true }, icon = AeroIcons.Plus),
            ),
        )
    }
    if (picking) {
        TaskPickerDialog(
            tasks = tasks,
            eventId = eventId,
            onPick = { draft.linkedTaskId = it; picking = false },
            onDismiss = { picking = false },
        )
    }
    if (creating) {
        TaskEditDialog(
            task = draft.taskPrefill(),
            defaultQuadrant = Quadrant.SCHEDULE,
            firstDayOfWeek = firstDayOfWeek,
            onSave = { callbacks.createTask(it); creating = false },
            onDismiss = { creating = false },
        )
    }
}

/** Open tasks first (by quadrant, then display order); completed ones last. */
fun tasksForPicking(tasks: List<Task>): List<Task> =
    tasks.sortedWith(compareBy<Task> { it.completed }.thenBy { it.quadrant.ordinal }.then(TaskDisplayOrder))

@Composable
fun TaskPickerDialog(tasks: List<Task>, eventId: Long, onPick: (Long) -> Unit, onDismiss: () -> Unit) {
    val colors = AeroTheme.colors
    val ordered = tasksForPicking(tasks)
    AeroDialog(
        title = stringResource(R.string.link_task_title),
        onDismissRequest = onDismiss,
        buttons = listOf(DialogButton(stringResource(R.string.cancel), onDismiss)),
    ) {
        if (ordered.isEmpty()) {
            Text(stringResource(R.string.link_task_none), color = colors.textSecondary, modifier = Modifier.padding(vertical = 12.dp))
            return@AeroDialog
        }
        LazyColumn(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp)
                .border(1.dp, colors.paneBorder)
                .background(colors.contentPane)
                .testTag(LinkTags.PICKER),
        ) {
            items(ordered, key = { it.id }) { task ->
                ExplorerListItem(onClick = { onPick(task.id) }, modifier = Modifier.testTag(LinkTags.pick(task.id))) {
                    Box(Modifier.size(width = 5.dp, height = 32.dp).clip(AeroShapes.Small).background(task.quadrant.hue))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            task.title,
                            style = AeroTheme.typography.bodyStrong.copy(textDecoration = if (task.completed) TextDecoration.LineThrough else null),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val notes = buildList {
                            add(stringResource(task.quadrant.titleRes))
                            if (task.linkedEventId != null && task.linkedEventId != eventId) add(stringResource(R.string.link_task_taken))
                        }
                        Text(notes.joinToString(" · "), style = AeroTheme.typography.small, color = colors.textSecondary, maxLines = 2)
                    }
                }
            }
        }
    }
}

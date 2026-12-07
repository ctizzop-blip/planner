package com.planner.feature.tasks

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.planner.R
import com.planner.domain.tasks.Quadrant
import com.planner.domain.tasks.Task
import com.planner.ui.theme.AeroTheme
import com.planner.ui.theme.components.AeroCheckbox
import com.planner.ui.theme.components.AeroContextMenu
import com.planner.ui.theme.components.MenuEntry
import com.planner.ui.theme.components.drawSelectionPublic
import com.planner.ui.theme.icons.AeroIcons
import java.time.Instant

/** Everything a task row can ask its screen to do. */
interface TaskActions {
    fun open(task: Task)
    fun setCompleted(task: Task, completed: Boolean)
    fun moveTo(task: Task, quadrant: Quadrant)
    fun delete(task: Task)
    /** Opens the event editor prefilled from the task; the new event is linked to it. */
    fun newEventFromTask(task: Task)
    /** Lets the user pick an existing event to link. */
    fun linkExistingEvent(task: Task)
    fun unlinkEvent(task: Task)
    fun openLinkedEvent(task: Task)
}

/**
 * Explorer-style task row: checkbox, title (struck through when done), due/delegate line, chain-link
 * badge for linked events. Tap opens, long-press opens the context menu, long-press + drag moves it.
 */
@Composable
fun TaskRow(
    task: Task,
    actions: TaskActions,
    modifier: Modifier = Modifier,
    showDetails: Boolean = true,
    drag: TaskDragCallbacks? = null,
    now: Instant = Instant.now(),
) {
    val colors = AeroTheme.colors
    val haptics = LocalHapticFeedback.current
    val locale = LocalConfiguration.current.locales[0]
    var pressed by remember { mutableStateOf(false) }
    var menuAt by remember { mutableStateOf<IntOffset?>(null) }
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val currentTask by rememberUpdatedState(task)
    val lit by animateFloatAsState(if (pressed || menuAt != null) 1f else 0f, tween(if (pressed) 50 else 220), label = "rowLit")

    val menuLabel = stringResource(R.string.cd_open_menu)
    val moveLabels = Quadrant.entries.associateWith { stringResource(R.string.task_move_to_named, stringResource(it.titleRes)) }
    val completeLabel = stringResource(if (task.completed) R.string.menu_mark_incomplete else R.string.menu_complete)
    val deleteLabel = stringResource(R.string.menu_delete)
    val newEventLabel = stringResource(R.string.menu_new_event_from_task)
    val linkEventLabel = stringResource(R.string.menu_link_existing_event)
    val openEventLabel = stringResource(R.string.cd_open_linked_event)
    val unlinkLabel = stringResource(R.string.menu_unlink_event)

    Box(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 44.dp)
                .onGloballyPositioned { coords = it }
                .testTag("task_${task.id}")
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    onClick { actions.open(currentTask); true }
                    onLongClick(menuLabel) { menuAt = IntOffset.Zero; true }
                    customActions = buildList {
                        add(CustomAccessibilityAction(completeLabel) { actions.setCompleted(currentTask, !currentTask.completed); true })
                        Quadrant.entries.filter { it != task.quadrant }.forEach { q ->
                            add(CustomAccessibilityAction(moveLabels.getValue(q)) { actions.moveTo(currentTask, q); true })
                        }
                        if (task.linkedEventId == null) {
                            add(CustomAccessibilityAction(newEventLabel) { actions.newEventFromTask(currentTask); true })
                            add(CustomAccessibilityAction(linkEventLabel) { actions.linkExistingEvent(currentTask); true })
                        } else {
                            add(CustomAccessibilityAction(openEventLabel) { actions.openLinkedEvent(currentTask); true })
                            add(CustomAccessibilityAction(unlinkLabel) { actions.unlinkEvent(currentTask); true })
                        }
                        add(CustomAccessibilityAction(deleteLabel) { actions.delete(currentTask); true })
                    }
                }
                .taskGestures(
                    task = { currentTask },
                    coordinates = { coords },
                    onPressedChange = { pressed = it },
                    onTap = { actions.open(currentTask) },
                    onLongPress = { menuAt = IntOffset(it.x.toInt(), it.y.toInt()) },
                    onLongPressStart = { haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
                    drag = drag,
                )
                .drawBehind {
                    drawSelectionPublic(colors.hoverTop, colors.selectionBottom, colors.selectionBorder, 3.dp.toPx(), lit)
                }
                .padding(start = 2.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AeroCheckbox(
                checked = task.completed,
                onCheckedChange = { actions.setCompleted(task, it) },
                modifier = Modifier.semantics { contentDescription = completeLabel },
            )
            Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
                Text(
                    task.title,
                    style = AeroTheme.typography.body.copy(
                        color = if (task.completed) colors.textSecondary else colors.text,
                        textDecoration = if (task.completed) TextDecoration.LineThrough else null,
                    ),
                    maxLines = if (showDetails) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val due = task.due
                val details = buildList {
                    if (due != null) add(formatDue(due, locale))
                    task.delegatedTo?.let { add(stringResource(R.string.task_delegated_to, it)) }
                    if (showDetails && task.notes.isNotBlank()) add(task.notes.lineSequence().first())
                }
                if (details.isNotEmpty()) {
                    val overdue = due != null && !task.completed && due.isOverdue(now)
                    Text(
                        details.joinToString(" · "),
                        style = AeroTheme.typography.small.copy(color = if (overdue) OverdueRed(colors.isDark) else colors.textSecondary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (task.linkedEventId != null) {
                Spacer(Modifier.width(4.dp))
                Box(
                    Modifier
                        .size(40.dp)
                        .clickable(onClickLabel = stringResource(R.string.cd_open_linked_event), role = Role.Button) { actions.openLinkedEvent(task) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(AeroIcons.Link, stringResource(R.string.cd_linked_event), Modifier.size(16.dp), tint = colors.accent)
                }
            }
        }
        AeroContextMenu(
            expanded = menuAt != null,
            onDismissRequest = { menuAt = null },
            offset = menuAt ?: IntOffset.Zero,
            entries = taskMenu(task, actions),
        )
    }
}

private fun OverdueRed(dark: Boolean) = if (dark) androidx.compose.ui.graphics.Color(0xFFFF8A80) else androidx.compose.ui.graphics.Color(0xFFC0281E)

@Composable
fun taskMenu(task: Task, actions: TaskActions): List<MenuEntry> {
    val moveItems = Quadrant.entries.map { q ->
        MenuEntry.Item(stringResource(q.titleRes), onClick = { actions.moveTo(task, q) }, enabled = q != task.quadrant)
    }
    return listOf(
        MenuEntry.Item(
            stringResource(if (task.completed) R.string.menu_mark_incomplete else R.string.menu_complete),
            onClick = { actions.setCompleted(task, !task.completed) },
            icon = AeroIcons.Check,
        ),
        MenuEntry.Item(stringResource(R.string.menu_edit), onClick = { actions.open(task) }, icon = AeroIcons.Edit),
        MenuEntry.Item(stringResource(R.string.menu_move_to), submenu = moveItems),
        if (task.linkedEventId == null) {
            MenuEntry.Item(
                stringResource(R.string.menu_add_to_calendar),
                icon = AeroIcons.Calendar,
                submenu = listOf(
                    MenuEntry.Item(stringResource(R.string.menu_new_event_from_task), onClick = { actions.newEventFromTask(task) }),
                    MenuEntry.Item(stringResource(R.string.menu_link_existing_event), onClick = { actions.linkExistingEvent(task) }),
                ),
            )
        } else {
            MenuEntry.Item(stringResource(R.string.cd_open_linked_event), onClick = { actions.openLinkedEvent(task) }, icon = AeroIcons.Calendar)
        },
        *listOfNotNull(
            task.linkedEventId?.let { MenuEntry.Item(stringResource(R.string.menu_unlink_event), onClick = { actions.unlinkEvent(task) }, icon = AeroIcons.Link) },
        ).toTypedArray(),
        MenuEntry.Separator,
        MenuEntry.Item(stringResource(R.string.menu_delete), onClick = { actions.delete(task) }, icon = AeroIcons.Delete),
    )
}

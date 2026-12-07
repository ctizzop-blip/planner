package com.planner.feature.tasks

import com.planner.ui.theme.LocalCompactHeight

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.planner.R
import com.planner.domain.tasks.Quadrant
import com.planner.domain.tasks.Task
import com.planner.ui.shell.ScreenWindow
import com.planner.ui.theme.AeroShapes
import com.planner.ui.theme.AeroTheme
import com.planner.ui.theme.components.AeroCheckbox
import com.planner.ui.theme.components.AeroInfoBar
import com.planner.ui.theme.components.AeroWindow
import com.planner.ui.theme.components.GlossyButton
import com.planner.ui.theme.icons.AeroIcons
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** Which task the editor dialog is showing. */
sealed interface EditRequest {
    data class New(val quadrant: Quadrant) : EditRequest
    data class Existing(val task: Task) : EditRequest
}

/** Callbacks a tasks screen needs from its host. */
class TasksCallbacks(
    val save: (Task) -> Unit,
    val setCompleted: (Task, Boolean) -> Unit,
    val moveTo: (Task, Quadrant) -> Unit,
    val delete: (Task) -> Unit,
    val undo: () -> Unit,
    val dismissUndo: (Long) -> Unit,
    val setShowCompleted: (Boolean) -> Unit,
    val openQuadrant: (Quadrant) -> Unit = {},
    val openLinkedEvent: (Task) -> Unit = {},
    val newEventFromTask: (Task) -> Unit = {},
    val linkExistingEvent: (Task) -> Unit = {},
    val unlinkEvent: (Task) -> Unit = {},
)

/** Navigation a tasks screen needs from the app shell. */
class TaskNavigation(
    val openQuadrant: (Quadrant) -> Unit = {},
    /** Opens the event editor prefilled from this task. */
    val newEventFromTask: (Task) -> Unit = {},
    val openEvent: (Long) -> Unit = {},
)

private fun TasksViewModel.callbacks(nav: TaskNavigation, links: TaskLinkViewModel, pick: (Task) -> Unit) = TasksCallbacks(
    save = { save(it) },
    setCompleted = { t, c -> setCompleted(t, c) },
    moveTo = { t, q -> moveTo(t, q) },
    delete = { delete(it) },
    undo = { undoDelete() },
    dismissUndo = { dismissUndo(it) },
    setShowCompleted = { setShowCompleted(it) },
    openQuadrant = nav.openQuadrant,
    openLinkedEvent = { t -> t.linkedEventId?.let(nav.openEvent) },
    newEventFromTask = nav.newEventFromTask,
    linkExistingEvent = pick,
    unlinkEvent = { links.unlink(it.id) },
)

private fun TasksUiState.allTasks(): List<Task> = all

// ====================================================================== Matrix

@Composable
fun MatrixScreen(
    nav: TaskNavigation,
    viewModel: TasksViewModel = hiltViewModel(),
    links: TaskLinkViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var picking by rememberSaveable { mutableStateOf<Long?>(null) }
    val callbacks = remember(viewModel, links) { viewModel.callbacks(nav, links) { picking = it.id } }
    MatrixContent(state, callbacks)
    EventPickerHost(picking, state.allTasks(), links) { picking = null }
}

/** Stateless Tasks window: 2×2 matrix with drag and drop, editor dialog and undo bar. */
@Composable
fun MatrixContent(state: TasksUiState, callbacks: TasksCallbacks) {
    var editing by remember { mutableStateOf<EditRequest?>(null) }
    val compact = LocalCompactHeight.current
    val onNew = { editing = EditRequest.New(Quadrant.DO) }
    ScreenWindow(
        title = stringResource(R.string.tab_tasks),
        icon = AeroIcons.Tasks,
        // Short windows: the toolbar moves into the title bar so each quadrant shows more rows.
        titleActions = { if (compact) TasksTitleActions(state.showCompleted, callbacks.setShowCompleted, onNew) },
    ) {
        MatrixBody(state, callbacks, compact, onNew) { editing = it }
    }
    EditorHost(editing, state, callbacks) { editing = null }
}

@Composable
private fun MatrixBody(
    state: TasksUiState,
    callbacks: TasksCallbacks,
    compact: Boolean,
    onNew: () -> Unit,
    onEdit: (EditRequest) -> Unit,
) {
    val drag = remember { MatrixDragState() }
    drag.onDrop = { task, q -> callbacks.moveTo(task, q) }
    val actions = rememberTaskActions(callbacks) { onEdit(EditRequest.Existing(it)) }
    var origin by remember { mutableStateOf(Offset.Zero) }

    Box(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }) {
        Column(Modifier.fillMaxSize()) {
            if (!compact) TasksToolbar(showCompleted = state.showCompleted, onShowCompleted = callbacks.setShowCompleted, onNew = onNew)
            val gap = if (compact) 4.dp else 8.dp
            Column(
                Modifier.weight(1f).fillMaxWidth().padding(start = gap, end = gap, bottom = gap, top = if (compact) gap else 0.dp),
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                listOf(Quadrant.DO to Quadrant.SCHEDULE, Quadrant.DELEGATE to Quadrant.ELIMINATE).forEach { (a, b) ->
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        listOf(a, b).forEach { q ->
                            QuadrantWindow(
                                quadrant = q,
                                tasks = state.byQuadrant[q].orEmpty(),
                                openCount = state.openCounts[q] ?: 0,
                                highlighted = drag.hovered == q && drag.task?.quadrant != q,
                                actions = actions,
                                drag = drag,
                                onOpen = { callbacks.openQuadrant(q) },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .onGloballyPositioned { drag.quadrantBounds[q] = it.boundsInRoot() },
                            )
                        }
                    }
                }
            }
        }

        // Drag ghost: a translucent copy of the row following the finger.
        drag.task?.let { task ->
            Box(
                Modifier
                    .offset { (drag.pointer - origin).let { IntOffset(it.x.roundToInt() - 120.dp.roundToPx(), it.y.roundToInt() - 28.dp.roundToPx()) } }
                    .widthIn(max = 240.dp)
                    .graphicsLayer { alpha = 0.78f; scaleX = 1.04f; scaleY = 1.04f }
                    .background(AeroTheme.colors.selectionTop, AeroShapes.Control)
                    .border(1.dp, AeroTheme.colors.selectionBorder, AeroShapes.Control)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Text(task.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        UndoBarHost(state.undo, callbacks, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun QuadrantWindow(
    quadrant: Quadrant,
    tasks: List<Task>,
    openCount: Int,
    highlighted: Boolean,
    actions: TaskActions,
    drag: TaskDragCallbacks,
    onOpen: () -> Unit,
    modifier: Modifier,
) {
    val colors = AeroTheme.colors
    val title = stringResource(quadrant.titleRes)
    AeroWindow(
        title = title,
        tint = colors.glassFor(quadrant.hue),
        onTitleClick = onOpen,
        titleClickLabel = stringResource(R.string.task_open_quadrant, title),
        highlighted = highlighted,
        blurBackdrop = false,
        shadowElevation = 4.dp,
        bodyColor = colors.contentPane,
        modifier = modifier.testTag("quadrant_${quadrant.name}"),
        titleActions = { CountBadge(openCount) },
    ) {
        if (tasks.isEmpty()) {
            Text(
                stringResource(R.string.task_empty),
                style = AeroTheme.typography.small,
                modifier = Modifier.align(Alignment.Center).padding(8.dp),
            )
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(2.dp)) {
                items(tasks, key = { it.id }) { task ->
                    TaskRow(task, actions, showDetails = false, drag = drag, modifier = Modifier.animateItem())
                }
            }
        }
    }
}

@Composable
private fun CountBadge(count: Int) {
    val colors = AeroTheme.colors
    val description = pluralStringResource(R.plurals.task_open_count, count, count)
    Text(
        count.toString(),
        style = AeroTheme.typography.small.copy(color = colors.titleText),
        modifier = Modifier
            .semantics { contentDescription = description }
            .background(androidx.compose.ui.graphics.Color.White.copy(alpha = if (colors.isDark) 0.12f else 0.55f), RoundedCornerShape(50))
            .border(1.dp, colors.glassOuterBorder.copy(alpha = 0.4f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 1.dp),
    )
}

// ====================================================================== Single quadrant

@Composable
fun QuadrantListScreen(
    onClose: () -> Unit,
    nav: TaskNavigation,
    viewModel: TasksViewModel = hiltViewModel(),
    links: TaskLinkViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val quadrant = viewModel.quadrant ?: Quadrant.DO
    var picking by rememberSaveable { mutableStateOf<Long?>(null) }
    val callbacks = remember(viewModel, links) { viewModel.callbacks(nav, links) { picking = it.id } }
    ScreenWindow(
        title = stringResource(quadrant.titleRes) + " — " + stringResource(quadrant.subtitleRes),
        tint = AeroTheme.colors.glassFor(quadrant.hue),
        onClose = onClose,
    ) {
        QuadrantListContent(quadrant, state, callbacks, initialEditId = viewModel.initialEditId)
    }
    EventPickerHost(picking, state.allTasks(), links) { picking = null }
}

/** [initialEditId]: open the editor for this task once it has loaded (from an event's link badge). */
@Composable
fun QuadrantListContent(quadrant: Quadrant, state: TasksUiState, callbacks: TasksCallbacks, initialEditId: Long? = null) {
    var editing by remember { mutableStateOf<EditRequest?>(null) }
    var initialHandled by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.loaded, initialEditId) {
        if (!initialHandled && state.loaded && initialEditId != null) {
            initialHandled = true
            state.allTasks().firstOrNull { it.id == initialEditId }?.let { editing = EditRequest.Existing(it) }
        }
    }
    val actions = rememberTaskActions(callbacks) { editing = EditRequest.Existing(it) }
    val tasks = state.byQuadrant[quadrant].orEmpty()
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TasksToolbar(state.showCompleted, callbacks.setShowCompleted) { editing = EditRequest.New(quadrant) }
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 8.dp, bottom = 8.dp)
                    .border(1.dp, AeroTheme.colors.paneBorder)
                    .background(AeroTheme.colors.contentPane),
            ) {
                if (tasks.isEmpty()) {
                    Text(stringResource(R.string.task_empty), style = AeroTheme.typography.small, modifier = Modifier.align(Alignment.Center))
                } else {
                    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(4.dp)) {
                        items(tasks, key = { it.id }) { task ->
                            TaskRow(task, actions, showDetails = true, modifier = Modifier.animateItem())
                        }
                    }
                }
            }
        }
        UndoBarHost(state.undo, callbacks, Modifier.align(Alignment.BottomCenter))
    }
    EditorHost(editing, state, callbacks) { editing = null }
}

// ====================================================================== Shared pieces

@Composable
private fun rememberTaskActions(callbacks: TasksCallbacks, onOpen: (Task) -> Unit): TaskActions =
    remember(callbacks) {
        object : TaskActions {
            override fun open(task: Task) = onOpen(task)
            override fun setCompleted(task: Task, completed: Boolean) = callbacks.setCompleted(task, completed)
            override fun moveTo(task: Task, quadrant: Quadrant) = callbacks.moveTo(task, quadrant)
            override fun delete(task: Task) = callbacks.delete(task)
            override fun newEventFromTask(task: Task) = callbacks.newEventFromTask(task)
            override fun linkExistingEvent(task: Task) = callbacks.linkExistingEvent(task)
            override fun unlinkEvent(task: Task) = callbacks.unlinkEvent(task)
            override fun openLinkedEvent(task: Task) = callbacks.openLinkedEvent(task)
        }
    }

@Composable
private fun TasksToolbar(showCompleted: Boolean, onShowCompleted: (Boolean) -> Unit, onNew: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlossyButton(onClick = onNew, modifier = Modifier.testTag("new_task")) {
            Icon(AeroIcons.Plus, null, Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.task_new))
        }
        Spacer(Modifier.weight(1f))
        AeroCheckbox(showCompleted, onShowCompleted, label = stringResource(R.string.task_show_completed))
    }
}

@Composable
private fun TasksTitleActions(showCompleted: Boolean, onShowCompleted: (Boolean) -> Unit, onNew: () -> Unit) {
    val newLabel = stringResource(R.string.task_new)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        AeroCheckbox(showCompleted, onShowCompleted, label = stringResource(R.string.task_show_completed))
        GlossyButton(
            onClick = onNew,
            modifier = Modifier.testTag("new_task").semantics { contentDescription = newLabel },
            minHeight = 26.dp,
            minWidth = 30.dp,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
        ) {
            Icon(AeroIcons.Plus, null, Modifier.size(14.dp))
        }
    }
}

@Composable
private fun UndoBarHost(undo: UndoNotice?, callbacks: TasksCallbacks, modifier: Modifier) {
    AnimatedVisibility(
        visible = undo != null,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier.padding(12.dp),
    ) {
        var shown by remember { mutableStateOf(undo) }
        if (undo != null) shown = undo
        shown?.let { notice ->
            LaunchedEffect(notice.key) {
                delay(6_000)
                callbacks.dismissUndo(notice.key)
            }
            AeroInfoBar(
                message = stringResource(R.string.task_deleted, notice.title),
                actionLabel = stringResource(R.string.undo),
                onAction = callbacks.undo,
                onDismiss = { callbacks.dismissUndo(notice.key) },
            )
        }
    }
}

@Composable
private fun EditorHost(editing: EditRequest?, state: TasksUiState, callbacks: TasksCallbacks, onDone: () -> Unit) {
    when (editing) {
        null -> Unit
        is EditRequest.New -> TaskEditDialog(null, editing.quadrant, state.firstDayOfWeek, { callbacks.save(it); onDone() }, onDone)
        is EditRequest.Existing -> TaskEditDialog(editing.task, editing.task.quadrant, state.firstDayOfWeek, { callbacks.save(it); onDone() }, onDone)
    }
}

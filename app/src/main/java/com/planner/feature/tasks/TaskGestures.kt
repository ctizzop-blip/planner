package com.planner.feature.tasks

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.runtime.mutableStateMapOf
import com.planner.domain.tasks.Quadrant
import com.planner.domain.tasks.Task

/** Callbacks for dragging a task; positions are in root (window) coordinates. */
interface TaskDragCallbacks {
    fun onDragStart(task: Task, rootPosition: Offset)
    fun onDrag(rootPosition: Offset)
    fun onDragEnd()
    fun onDragCancel()
}

/** Drag-and-drop state for the matrix: the task being dragged, the finger, and each quadrant's bounds. */
class MatrixDragState : TaskDragCallbacks {
    var task by mutableStateOf<Task?>(null)
        private set
    var pointer by mutableStateOf(Offset.Zero)
        private set
    val quadrantBounds = mutableStateMapOf<Quadrant, Rect>()
    var onDrop: (Task, Quadrant) -> Unit = { _, _ -> }

    val hovered: Quadrant?
        get() = if (task == null) null else quadrantBounds.entries.firstOrNull { it.value.contains(pointer) }?.key

    override fun onDragStart(task: Task, rootPosition: Offset) {
        this.task = task
        pointer = rootPosition
    }

    override fun onDrag(rootPosition: Offset) { pointer = rootPosition }

    override fun onDragEnd() {
        val t = task
        val target = hovered
        task = null
        if (t != null && target != null && target != t.quadrant) onDrop(t, target)
    }

    override fun onDragCancel() { task = null }
}

private sealed interface PressOutcome {
    data object Tap : PressOutcome
    data object Cancelled : PressOutcome
}

/**
 * One gesture detector for a task row:
 *  - tap → [onTap]
 *  - long press and release without moving → [onLongPress] (context menu at the touch point)
 *  - long press then move → drag via [drag]
 * Moving before the long-press timeout cancels, so the list can scroll normally.
 */
fun Modifier.taskGestures(
    task: () -> Task,
    coordinates: () -> LayoutCoordinates?,
    onPressedChange: (Boolean) -> Unit,
    onTap: () -> Unit,
    onLongPress: (Offset) -> Unit,
    onLongPressStart: () -> Unit,
    drag: TaskDragCallbacks?,
): Modifier = pointerInput(drag) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = true)
        onPressedChange(true)
        val slop = viewConfiguration.touchSlop
        val outcome = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            var result: PressOutcome? = null
            while (result == null) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                result = when {
                    change == null || change.isConsumed -> PressOutcome.Cancelled
                    !change.pressed -> { change.consume(); PressOutcome.Tap }
                    (change.position - down.position).getDistance() > slop -> PressOutcome.Cancelled
                    else -> null
                }
            }
            result
        }
        when (outcome) {
            PressOutcome.Tap -> { onPressedChange(false); onTap() }
            PressOutcome.Cancelled -> onPressedChange(false)
            null -> {
                // Long press reached.
                onLongPressStart()
                val start = down.position
                var dragging = false
                var finished = false
                while (!finished) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                    if (change == null) {
                        if (dragging) drag?.onDragCancel()
                        onPressedChange(false)
                        return@awaitEachGesture
                    }
                    if (!change.pressed) { finished = true; change.consume(); continue }
                    change.consume()
                    if (!dragging && drag != null && (change.position - start).getDistance() > slop) {
                        dragging = true
                        onPressedChange(false)
                        drag.onDragStart(task(), coordinates()?.localToRoot(start) ?: start)
                    }
                    if (dragging) coordinates()?.let { drag?.onDrag(it.localToRoot(change.position)) }
                }
                onPressedChange(false)
                if (dragging) drag?.onDragEnd() else onLongPress(start)
            }
        }
    }
}

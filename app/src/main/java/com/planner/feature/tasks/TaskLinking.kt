package com.planner.feature.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.planner.R
import com.planner.data.repo.EventRepository
import com.planner.data.repo.LinkRepository
import com.planner.domain.calendar.Event
import com.planner.domain.calendar.Occurrence
import com.planner.domain.calendar.Recurrence
import com.planner.domain.calendar.Repeat
import com.planner.domain.tasks.Task
import com.planner.feature.calendar.formatOccurrenceTime
import com.planner.feature.calendar.mediumDate
import com.planner.ui.theme.AeroShapes
import com.planner.ui.theme.AeroTheme
import com.planner.ui.theme.components.AeroDialog
import com.planner.ui.theme.components.DialogButton
import com.planner.ui.theme.components.ExplorerListItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

/** An event offered in the "Link to existing event" picker, with the occurrence to show. */
data class EventChoice(val event: Event, val shown: Occurrence, val upcoming: Boolean)

/**
 * Upcoming events first (soonest next occurrence first), then past one-off events (most recent
 * first). Repeating events always have a next occurrence, so they are never "past".
 */
fun eventChoices(events: List<Event>, now: Instant, zone: ZoneId): List<EventChoice> {
    val (upcoming, past) = events.map { e ->
        val next = Recurrence.firstStartingAfter(e, now, zone)
        if (next != null) EventChoice(e, next, upcoming = true) else EventChoice(e, Recurrence.nth(e, 0, zone), upcoming = false)
    }.partition { it.upcoming }
    return upcoming.sortedBy { it.shown.start } + past.sortedByDescending { it.shown.start }
}

@HiltViewModel
class TaskLinkViewModel @Inject constructor(
    events: EventRepository,
    private val links: LinkRepository,
    private val clock: Clock,
) : ViewModel() {
    val choices: StateFlow<List<EventChoice>> = events.observeEvents()
        .map { eventChoices(it, clock.instant(), clock.zone) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun link(taskId: Long, eventId: Long) = viewModelScope.launch { links.link(taskId, eventId) }
    fun unlink(taskId: Long) = viewModelScope.launch { links.unlinkTask(taskId) }
}

/** Dialog listing events to link [task] to. */
@Composable
fun EventPickerDialog(task: Task, choices: List<EventChoice>, onPick: (Long) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val colors = AeroTheme.colors
    AeroDialog(
        title = stringResource(R.string.link_event_title),
        onDismissRequest = onDismiss,
        buttons = listOf(DialogButton(stringResource(R.string.cancel), onDismiss)),
    ) {
        Text(stringResource(R.string.link_event_prompt, task.title), modifier = Modifier.padding(bottom = 8.dp))
        if (choices.isEmpty()) {
            Text(stringResource(R.string.link_event_none), color = colors.textSecondary, modifier = Modifier.padding(vertical = 12.dp))
            return@AeroDialog
        }
        LazyColumn(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp)
                .border(1.dp, colors.paneBorder)
                .background(colors.contentPane)
                .testTag("event_picker"),
        ) {
            items(choices, key = { it.event.id }) { c ->
                val o = c.shown
                val whenText = mediumDate(context).format(o.start.toLocalDate()) + " · " +
                    formatOccurrenceTime(context, o.start, o.end, o.allDay)
                val linkedElsewhere = c.event.linkedTaskId != null && c.event.linkedTaskId != task.id
                ExplorerListItem(onClick = { onPick(c.event.id) }, modifier = Modifier.testTag("pick_event_${c.event.id}")) {
                    Box(Modifier.size(width = 5.dp, height = 32.dp).clip(AeroShapes.Small).background(Color(c.event.color)))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            c.event.title.ifBlank { stringResource(R.string.event_untitled) },
                            style = AeroTheme.typography.bodyStrong,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val notes = buildList {
                            add(whenText)
                            if (c.event.repeat != Repeat.NONE) add(stringResource(R.string.link_event_repeats))
                            if (!c.upcoming) add(stringResource(R.string.link_event_past))
                            if (linkedElsewhere) add(stringResource(R.string.link_event_taken))
                        }
                        Text(notes.joinToString(" · "), style = AeroTheme.typography.small, color = colors.textSecondary, maxLines = 2)
                    }
                }
            }
        }
    }
}

/** Shows the picker for the task with [taskId] (when not null). */
@Composable
fun EventPickerHost(taskId: Long?, tasks: List<Task>, viewModel: TaskLinkViewModel, onDismiss: () -> Unit) {
    if (taskId == null) return
    val task = tasks.firstOrNull { it.id == taskId } ?: return
    val choices by viewModel.choices.collectAsStateWithLifecycle()
    EventPickerDialog(task, choices, onPick = { viewModel.link(task.id, it); onDismiss() }, onDismiss = onDismiss)
}

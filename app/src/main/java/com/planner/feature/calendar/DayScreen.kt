package com.planner.feature.calendar

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.rememberScrollState
import com.planner.ui.theme.LocalCompactHeight

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.planner.R
import com.planner.data.device.DeviceCalendarRepository
import com.planner.data.repo.EventRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import com.planner.data.repo.TaskRepository
import com.planner.domain.calendar.Occurrence
import com.planner.domain.calendar.Recurrence
import com.planner.domain.calendar.TimelineBlock
import com.planner.domain.calendar.TimelineLayout
import com.planner.ui.shell.ScreenWindow
import com.planner.ui.theme.AeroShapes
import com.planner.ui.theme.AeroTheme
import com.planner.ui.theme.components.GlossyButton
import com.planner.ui.theme.components.drawOuterGlow
import com.planner.ui.theme.icons.AeroIcons
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject
import kotlin.math.roundToInt

data class DayUiState(
    val date: LocalDate,
    val today: LocalDate,
    val now: Instant,
    val zone: ZoneId = ZoneId.systemDefault(),
    val allDay: List<Occurrence> = emptyList(),
    val blocks: List<TimelineBlock> = emptyList(),
    /** Event to glow and scroll to (from a notification), or -1. */
    val highlight: Long = -1L,
    /** Ids of completed tasks that are linked to events (their events show a checkmark). */
    val doneTaskIds: Set<Long> = emptySet(),
    val loaded: Boolean = false,
)

@HiltViewModel
class DayViewModel @Inject constructor(
    repository: EventRepository,
    tasks: TaskRepository,
    device: DeviceCalendarRepository,
    private val clock: Clock,
    private val saved: SavedStateHandle,
) : ViewModel() {
    private val initial: LocalDate = saved.get<String>(CalendarRoutes.DATE_ARG)
        ?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: LocalDate.now(clock)
    private val dateFlow = saved.getStateFlow(KEY_DATE, initial.toEpochDay())
    private val highlight: Long = saved.get<Long>(CalendarRoutes.HIGHLIGHT_ARG) ?: -1L

    @OptIn(ExperimentalCoroutinesApi::class)
    private val deviceEvents = dateFlow.flatMapLatest { d ->
        val date = LocalDate.ofEpochDay(d)
        device.observe(date, date.plusDays(1), clock.zone)
    }

    val state: StateFlow<DayUiState> = combine(
        combine(repository.observeEvents(), deviceEvents) { own, external -> own + external },
        dateFlow,
        minuteTicker(clock),
        tasks.observeTasks(),
    ) { events, day, now, allTasks ->
        val date = LocalDate.ofEpochDay(day)
        val occurrences = Recurrence.on(events, date, clock.zone)
        DayUiState(
            date = date,
            today = now.atZone(clock.zone).toLocalDate(),
            now = now,
            zone = clock.zone,
            allDay = occurrences.filter { it.allDay },
            blocks = TimelineLayout.layout(occurrences, date),
            highlight = highlight,
            doneTaskIds = allTasks.filter { it.completed }.mapTo(HashSet()) { it.id },
            loaded = true,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DayUiState(initial, LocalDate.now(clock), clock.instant()))

    fun show(date: LocalDate) { saved[KEY_DATE] = date.toEpochDay() }

    private companion object { const val KEY_DATE = "dayEpoch" }
}

class DayCallbacks(
    val show: (LocalDate) -> Unit,
    val newEvent: (LocalDate, Int) -> Unit,
    val openEvent: (Long) -> Unit,
    val close: () -> Unit,
    val openExternal: (Occurrence) -> Unit = {},
) {
    fun open(o: Occurrence) = if (o.event.external != null) openExternal(o) else openEvent(o.event.id)
}

@Composable
fun DayScreen(
    onClose: () -> Unit,
    onNewEvent: (LocalDate, Int) -> Unit,
    onOpenEvent: (Long) -> Unit,
    viewModel: DayViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    DayContent(state, remember(viewModel) { DayCallbacks(viewModel::show, onNewEvent, onOpenEvent, onClose) { openInDeviceCalendar(context, it) } })
}

object DayTags {
    const val TIMELINE = "day_timeline"
    fun block(eventId: Long, index: Int) = "block_${eventId}_$index"
    fun hour(h: Int) = "hour_$h"
}

private val HourHeight = 60.dp
private val Gutter = 64.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DayContent(state: DayUiState, callbacks: DayCallbacks) {
    val context = LocalContext.current
    val colors = AeroTheme.colors
    val compact = LocalCompactHeight.current
    ScreenWindow(
        title = stringResource(R.string.calendar_day_view),
        icon = AeroIcons.Calendar,
        onClose = callbacks.close,
        // Short windows: Today and New move into the title bar so the timeline keeps its height.
        titleActions = { if (compact) DayTitleActions(state, callbacks) },
    ) {
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.padding(if (compact) 4.dp else 8.dp)) {
                CalendarHeader(
                    title = fullDate(context).format(state.date),
                    previousLabel = stringResource(R.string.cd_previous_day),
                    nextLabel = stringResource(R.string.cd_next_day),
                    onPrevious = { callbacks.show(state.date.minusDays(1)) },
                    onNext = { callbacks.show(state.date.plusDays(1)) },
                )
                if (!compact) Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlossyButton(stringResource(R.string.calendar_today), { callbacks.show(state.today) }, enabled = state.date != state.today)
                    Spacer(Modifier.weight(1f))
                    GlossyButton(onClick = { callbacks.newEvent(state.date, -1) }, modifier = Modifier.testTag(CalendarTags.NEW_EVENT)) {
                        Icon(AeroIcons.Plus, null, Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.event_new))
                    }
                }
                if (state.allDay.isNotEmpty() && compact) {
                    // One scrolling line of all-day events.
                    Row(
                        Modifier.fillMaxWidth().padding(top = 4.dp).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        state.allDay.forEach { o ->
                            AllDayChip(o, highlighted = o.event.id == state.highlight, done = o.event.linkedTaskId in state.doneTaskIds) {
                                callbacks.open(o)
                            }
                        }
                    }
                } else if (state.allDay.isNotEmpty()) {
                    FlowRow(
                        Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        state.allDay.forEach { o ->
                            AllDayChip(o, highlighted = o.event.id == state.highlight, done = o.event.linkedTaskId in state.doneTaskIds) {
                                callbacks.open(o)
                            }
                        }
                    }
                }
            }
            val pad = if (compact) 4.dp else 8.dp
            Timeline(state, callbacks, Modifier.weight(1f).padding(horizontal = pad).padding(bottom = pad))
        }
    }
}

@Composable
private fun DayTitleActions(state: DayUiState, callbacks: DayCallbacks) {
    val small = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
    val newLabel = stringResource(R.string.event_new)
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        GlossyButton({ callbacks.show(state.today) }, enabled = state.date != state.today, minHeight = 26.dp, contentPadding = small) {
            Text(stringResource(R.string.calendar_today), maxLines = 1)
        }
        GlossyButton(
            { callbacks.newEvent(state.date, -1) },
            Modifier.testTag(CalendarTags.NEW_EVENT).semantics { contentDescription = newLabel },
            minHeight = 26.dp,
            minWidth = 30.dp,
            contentPadding = small,
        ) {
            Icon(AeroIcons.Plus, null, Modifier.size(14.dp))
        }
    }
}

@Composable
private fun AllDayChip(o: Occurrence, highlighted: Boolean, done: Boolean, onClick: () -> Unit) {
    val colors = AeroTheme.colors
    val c = Color(o.event.color)
    Box(
        Modifier
            .drawBehind { if (highlighted) drawOuterGlow(colors.focusGlow, 4.dp.toPx(), 1f) }
            .clip(AeroShapes.Control)
            .background(Brush.verticalGradient(listOf(eventFillTop(c, colors), eventFillBottom(c, colors))))
            .border(1.dp, eventBorder(c, colors), AeroShapes.Control)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LinkMarks(linked = o.event.linkedTaskId != null, done = done)
            Text(
                o.event.title.ifBlank { stringResource(R.string.event_untitled) },
                color = eventText(colors),
                style = AeroTheme.typography.small,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun Timeline(state: DayUiState, callbacks: DayCallbacks, modifier: Modifier) {
    val context = LocalContext.current
    val colors = AeroTheme.colors
    val scroll = rememberScrollState()
    val hourPx = with(LocalDensity.current) { HourHeight.toPx() }
    val hourFmt = remember(context) { hourFormatter(context) }
    val timeFmt = remember(context) { timeFormatter(context) }

    LaunchedEffect(state.date, state.loaded) {
        if (!state.loaded) return@LaunchedEffect
        val target = state.blocks.firstOrNull { it.occurrence.event.id == state.highlight }?.startMinute
            ?: if (state.date == state.today) state.now.atZone(state.zone).toLocalTime().toSecondOfDay() / 60 - 60
            else state.blocks.minOfOrNull { it.startMinute }?.minus(30) ?: (8 * 60)
        scroll.scrollTo((target.coerceAtLeast(0) / 60f * hourPx).roundToInt())
    }

    Box(
        modifier
            .border(1.dp, colors.paneBorder)
            .background(colors.contentPane)
            .verticalScroll(scroll)
            .testTag(DayTags.TIMELINE),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(HourHeight * 24)) {
            // Hour rows: labels, grid lines, and tap-to-create.
            Column(Modifier.fillMaxSize()) {
                for (h in 0 until 24) {
                    val label = hourFmt.format(LocalTime.of(h, 0))
                    val cd = stringResource(R.string.cd_new_event_at, label)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(HourHeight)
                            .drawBehind {
                                drawLine(colors.rule, Offset(0f, 0f), Offset(size.width, 0f), density)
                                val half = size.height / 2
                                drawLine(colors.rule.copy(alpha = colors.rule.alpha * 0.45f), Offset(Gutter.toPx(), half), Offset(size.width, half), density)
                                drawLine(colors.rule, Offset(Gutter.toPx(), 0f), Offset(Gutter.toPx(), size.height), density)
                            }
                            .clickable(role = Role.Button) { callbacks.newEvent(state.date, h) }
                            .semantics { contentDescription = cd }
                            .testTag(DayTags.hour(h)),
                    ) {
                        Text(
                            label,
                            style = AeroTheme.typography.small,
                            color = colors.textSecondary,
                            maxLines = 1,
                            modifier = Modifier.width(Gutter).padding(start = 6.dp, top = 2.dp),
                        )
                    }
                }
            }
            val areaWidth = maxWidth - Gutter - 4.dp
            state.blocks.forEach { b ->
                val colWidth = areaWidth / b.columns
                val top = HourHeight * (b.startMinute / 60f)
                val height = HourHeight * ((b.endMinute - b.startMinute) / 60f)
                EventBlock(
                    block = b,
                    timeText = formatOnDay(context, b.occurrence, state.date),
                    highlighted = b.occurrence.event.id == state.highlight,
                    done = b.occurrence.event.linkedTaskId in state.doneTaskIds,
                    onClick = { callbacks.open(b.occurrence) },
                    modifier = Modifier
                        .offset { IntOffset((Gutter + colWidth * b.column).roundToPx() + 2, top.roundToPx()) }
                        .size(colWidth - 2.dp, height - 1.dp),
                )
            }
            if (state.date == state.today) {
                val minute = state.now.atZone(state.zone).toLocalTime().let { it.hour * 60 + it.minute }
                val nowLabel = stringResource(R.string.cd_now_line, timeFmt.format(state.now.atZone(state.zone).toLocalTime()))
                Box(
                    Modifier
                        .offset { IntOffset(Gutter.roundToPx() - 4, (minute / 60f * hourPx).roundToInt() - 4) }
                        .fillMaxWidth()
                        .height(8.dp)
                        .semantics { contentDescription = nowLabel }
                        .drawBehind {
                            val red = Color(0xFFD9342B)
                            drawCircle(red, radius = 4.dp.toPx(), center = Offset(4.dp.toPx(), size.height / 2))
                            drawLine(red, Offset(4.dp.toPx(), size.height / 2), Offset(size.width, size.height / 2), 2.dp.toPx())
                        },
                )
            }
        }
    }
}

@Composable
private fun EventBlock(block: TimelineBlock, timeText: String, highlighted: Boolean, done: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = AeroTheme.colors
    val event = block.occurrence.event
    val c = Color(event.color)
    val title = event.title.ifBlank { stringResource(R.string.event_untitled) }
    val doneLabel = stringResource(R.string.cd_task_done)
    Box(
        modifier
            .drawBehind {
                val r = 4.dp.toPx()
                if (highlighted) drawOuterGlow(colors.focusGlow, r, 1f)
                drawRoundRect(
                    Brush.verticalGradient(listOf(eventFillTop(c, colors), eventFillBottom(c, colors))),
                    cornerRadius = CornerRadius(r),
                )
                // Gloss: a white sheen over the top half.
                drawRoundRect(
                    Brush.verticalGradient(listOf(Color.White.copy(alpha = if (colors.isDark) 0.10f else 0.45f), Color.Transparent), endY = size.height / 2),
                    size = Size(size.width, size.height / 2),
                    cornerRadius = CornerRadius(r),
                )
                drawRoundRect(c, size = Size(4.dp.toPx(), size.height), cornerRadius = CornerRadius(r))
                drawRoundRect(eventBorder(c, colors), cornerRadius = CornerRadius(r), style = Stroke(density))
            }
            .clip(AeroShapes.Control)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = listOfNotNull(title, timeText, doneLabel.takeIf { done }).joinToString(", ") }
            .testTag(DayTags.block(event.id, block.occurrence.index))
            .padding(start = 8.dp, end = 4.dp, top = 2.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LinkMarks(linked = event.linkedTaskId != null, done = done)
                Text(title, style = AeroTheme.typography.small.copy(fontWeight = AeroTheme.typography.bodyStrong.fontWeight), color = eventText(colors), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (block.endMinute - block.startMinute >= 45) {
                Text(timeText, style = AeroTheme.typography.small, color = eventText(colors), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Small chain-link and checkmark glyphs before an event title (decorative; described by the parent). */
@Composable
private fun LinkMarks(linked: Boolean, done: Boolean) {
    val colors = AeroTheme.colors
    if (done) {
        Icon(AeroIcons.Check, null, Modifier.size(12.dp), tint = if (colors.isDark) DoneGreen(true) else Color(0xFF1B5E20))
        Spacer(Modifier.width(3.dp))
    } else if (linked) {
        Icon(AeroIcons.Link, null, Modifier.size(12.dp), tint = eventText(colors))
        Spacer(Modifier.width(3.dp))
    }
}

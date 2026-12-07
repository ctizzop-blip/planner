package com.planner.feature.calendar

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.planner.ui.theme.LocalCompactHeight

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.planner.R
import com.planner.domain.calendar.Occurrence
import com.planner.domain.tasks.Task
import com.planner.ui.shell.ScreenWindow
import com.planner.ui.theme.AeroShapes
import com.planner.ui.theme.AeroTheme
import com.planner.ui.theme.components.AeroLink
import com.planner.ui.theme.components.ExplorerListItem
import com.planner.ui.theme.components.GlossyButton
import com.planner.ui.theme.components.drawSelectionPublic
import com.planner.ui.theme.icons.AeroIcons
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

class CalendarCallbacks(
    val select: (LocalDate) -> Unit,
    val showMonth: (YearMonth) -> Unit,
    val zoomOut: () -> Unit,
    val showYear: (Int) -> Unit,
    val goToday: () -> Unit,
    val openDay: (LocalDate) -> Unit,
    val newEvent: (LocalDate) -> Unit,
    val openEvent: (Long) -> Unit,
    val openTask: (Task) -> Unit = {},
    val openExternal: (Occurrence) -> Unit = {},
) {
    fun open(o: Occurrence) = if (o.event.external != null) openExternal(o) else openEvent(o.event.id)
}

@Composable
fun CalendarScreen(
    onOpenDay: (LocalDate) -> Unit,
    onNewEvent: (LocalDate) -> Unit,
    onOpenEvent: (Long) -> Unit,
    onOpenTask: (Task) -> Unit,
    viewModel: CalendarViewModel = hiltViewModel(),
    permissions: ReminderPermissionViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val promptShown by permissions.promptShown.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val callbacks = remember(viewModel) {
        CalendarCallbacks(
            select = viewModel::select,
            showMonth = viewModel::showMonth,
            zoomOut = viewModel::zoomOut,
            showYear = viewModel::showYear,
            goToday = viewModel::goToday,
            openDay = onOpenDay,
            newEvent = onNewEvent,
            openEvent = onOpenEvent,
            openTask = onOpenTask,
            openExternal = { openInDeviceCalendar(context, it) },
        )
    }
    CalendarContent(state, callbacks) {
        ReminderPermissionBars(state.hasReminders, promptShown, permissions::notificationsAllowed, { permissions.markPromptShown() })
    }
}

@Composable
fun CalendarContent(state: CalendarUiState, callbacks: CalendarCallbacks, banner: @Composable () -> Unit = {}) {
    val compact = LocalCompactHeight.current
    ScreenWindow(
        title = stringResource(R.string.tab_calendar),
        icon = AeroIcons.Calendar,
        // Short windows: the toolbar moves into the title bar so the month grid fits.
        titleActions = { if (compact) CalendarTitleActions(state, callbacks) },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // Wide and short (landscape, large square): month and agenda side by side.
            val twoPane = compact && maxWidth >= 560.dp
            Column(Modifier.fillMaxSize()) {
                banner()
                if (twoPane) {
                    Row(Modifier.fillMaxSize()) {
                        LazyColumn(Modifier.weight(1.1f).fillMaxHeight().testTag(CalendarTags.LIST)) {
                            item(key = "month") { MonthOrYear(state, callbacks, Modifier.padding(top = 6.dp)) }
                            item(key = "bottom") { Spacer(Modifier.height(8.dp)) }
                        }
                        LazyColumn(Modifier.weight(1f).fillMaxHeight()) { agendaItems(state, callbacks) }
                    }
                } else {
                    LazyColumn(Modifier.fillMaxSize().testTag(CalendarTags.LIST)) {
                        if (!compact) item(key = "toolbar") { CalendarToolbar(state, callbacks) }
                        item(key = "month") { MonthOrYear(state, callbacks, Modifier.padding(top = if (compact) 4.dp else 0.dp)) }
                        agendaItems(state, callbacks)
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthOrYear(state: CalendarUiState, callbacks: CalendarCallbacks, modifier: Modifier = Modifier) {
    AnimatedContent(
        targetState = state.zoomedOut,
        transitionSpec = {
            val zoomingOut = targetState
            (fadeIn(tween(180)) + scaleIn(tween(220), initialScale = if (zoomingOut) 1.15f else 0.85f))
                .togetherWith(fadeOut(tween(120)) + scaleOut(tween(180), targetScale = if (zoomingOut) 0.85f else 1.15f))
        },
        label = "calendarZoom",
        modifier = modifier.padding(horizontal = 8.dp),
    ) { zoomed ->
        if (zoomed) YearView(state, callbacks) else MonthView(state, callbacks)
    }
}

private fun LazyListScope.agendaItems(state: CalendarUiState, callbacks: CalendarCallbacks) {
    item(key = "agendaHeader") { AgendaHeader(state, callbacks) }
    if (state.agenda.isEmpty()) {
        item(key = "agendaEmpty") {
            Text(
                stringResource(R.string.agenda_empty),
                color = AeroTheme.colors.textSecondary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }
    items(state.agenda, key = { "o_${it.event.id}_${it.index}" }) { o ->
        AgendaRow(
            o,
            state.selected,
            onClick = { callbacks.open(o) },
            linkedTask = o.event.linkedTaskId?.let(state.linkedTasks::get),
            onOpenTask = callbacks.openTask,
        )
    }
    item(key = "bottom") { Spacer(Modifier.height(16.dp)) }
}

/** Compact toolbar in the window's title bar: Today, day view and a "+" for a new event. */
@Composable
private fun CalendarTitleActions(state: CalendarUiState, callbacks: CalendarCallbacks) {
    val small = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        GlossyButton(callbacks.goToday, Modifier.testTag(CalendarTags.TODAY), minHeight = 26.dp, contentPadding = small) {
            Text(stringResource(R.string.calendar_today), maxLines = 1)
        }
        GlossyButton({ callbacks.openDay(state.selected) }, minHeight = 26.dp, contentPadding = small) {
            Text(stringResource(R.string.calendar_day_view), maxLines = 1)
        }
        val newLabel = stringResource(R.string.event_new)
        GlossyButton(
            { callbacks.newEvent(state.selected) },
            Modifier.testTag(CalendarTags.NEW_EVENT).semantics { contentDescription = newLabel },
            minHeight = 26.dp,
            minWidth = 30.dp,
            contentPadding = small,
        ) {
            Icon(AeroIcons.Plus, null, Modifier.size(14.dp))
        }
    }
}

object CalendarTags {
    const val LIST = "calendar_list"
    const val HEADER = "calendar_header"
    const val NEW_EVENT = "new_event"
    const val TODAY = "calendar_today"
    fun day(date: LocalDate) = "day_$date"
    fun month(month: YearMonth) = "month_$month"
}

@Composable
private fun CalendarToolbar(state: CalendarUiState, callbacks: CalendarCallbacks) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        GlossyButton(stringResource(R.string.calendar_today), callbacks.goToday, Modifier.testTag(CalendarTags.TODAY))
        GlossyButton(stringResource(R.string.calendar_day_view), { callbacks.openDay(state.selected) })
        Spacer(Modifier.weight(1f))
        GlossyButton(onClick = { callbacks.newEvent(state.selected) }, modifier = Modifier.testTag(CalendarTags.NEW_EVENT)) {
            Icon(AeroIcons.Plus, null, Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.event_new))
        }
    }
}

@Composable
private fun MonthView(state: CalendarUiState, callbacks: CalendarCallbacks) {
    val locale = LocalConfiguration.current.locales[0]
    val title = remember(state.month, locale) { DateTimeFormatter.ofPattern("LLLL yyyy", locale).format(state.month) }
    Column {
        CalendarHeader(
            title = title,
            previousLabel = stringResource(R.string.cd_previous_month),
            nextLabel = stringResource(R.string.cd_next_month),
            onPrevious = { callbacks.showMonth(state.month.minusMonths(1)) },
            onNext = { callbacks.showMonth(state.month.plusMonths(1)) },
            onTitleClick = callbacks.zoomOut,
            titleClickLabel = stringResource(R.string.cd_zoom_out_year),
            modifier = Modifier.testTag(CalendarTags.HEADER),
        )
        Spacer(Modifier.height(4.dp))
        MonthGrid(state, callbacks)
    }
}

@Composable
private fun MonthGrid(state: CalendarUiState, callbacks: CalendarCallbacks) {
    val colors = AeroTheme.colors
    val locale = LocalConfiguration.current.locales[0]
    val context = LocalContext.current
    val full = remember(locale) { fullDate(context) }
    val compact = LocalCompactHeight.current
    val days = remember(state.firstDayOfWeek) { (0..6).map { state.firstDayOfWeek.plus(it.toLong()) } }
    Column(
        Modifier
            .fillMaxWidth()
            .border(1.dp, colors.paneBorder)
            .background(colors.contentPane),
    ) {
        Row(Modifier.fillMaxWidth().background(colors.windowBody).padding(vertical = 4.dp)) {
            days.forEach { d ->
                Text(
                    d.getDisplayName(TextStyle.SHORT, locale),
                    style = AeroTheme.typography.small,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        state.weeks.forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { cell ->
                    val isSelected = cell.date == state.selected
                    val isToday = cell.date == state.today
                    val events = cell.markers.size + if (cell.more) 1 else 0
                    val eventsText = if (cell.markers.isEmpty()) "" else
                        ", " + pluralStringResource(R.plurals.cd_day_events, events, events)
                    Column(
                        Modifier
                            .weight(1f)
                            .heightIn(min = if (compact) 34.dp else 52.dp)
                            .drawBehind {
                                val line = colors.rule
                                drawLine(line, Offset(0f, 0f), Offset(size.width, 0f), density)
                                drawLine(line, Offset(size.width, 0f), Offset(size.width, size.height), density)
                                val corner = 3.dp.toPx()
                                val inset = 2.dp.toPx()
                                if (isSelected) {
                                    inset(inset) {
                                        drawSelectionPublic(colors.selectionTop, colors.selectionBottom, colors.selectionBorder, corner, 1f)
                                    }
                                }
                                if (isToday) {
                                    drawRoundRect(
                                        colors.accent,
                                        topLeft = Offset(inset, inset),
                                        size = Size(size.width - 2 * inset, size.height - 2 * inset),
                                        cornerRadius = CornerRadius(corner),
                                        style = Stroke(2 * density),
                                    )
                                }
                            }
                            .clickable(role = Role.Button) { callbacks.select(cell.date) }
                            .semantics {
                                contentDescription = full.format(cell.date) + eventsText
                                selected = isSelected
                            }
                            .testTag(CalendarTags.day(cell.date))
                            .padding(vertical = if (compact) 3.dp else 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            cell.date.dayOfMonth.toString(),
                            style = if (isToday) AeroTheme.typography.bodyStrong else AeroTheme.typography.body,
                            color = if (cell.inMonth) colors.text else colors.textDisabled,
                        )
                        Spacer(Modifier.height(if (compact) 2.dp else 4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            cell.markers.forEach { c ->
                                Box(Modifier.size(width = 10.dp, height = 4.dp).clip(AeroShapes.Small).background(Color(c)))
                            }
                            if (cell.more) {
                                Box(Modifier.size(4.dp).clip(AeroShapes.Small).background(colors.textSecondary))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YearView(state: CalendarUiState, callbacks: CalendarCallbacks) {
    val colors = AeroTheme.colors
    val locale = LocalConfiguration.current.locales[0]
    Column {
        CalendarHeader(
            title = state.year.toString(),
            previousLabel = stringResource(R.string.cd_previous_year),
            nextLabel = stringResource(R.string.cd_next_year),
            onPrevious = { callbacks.showYear(state.year - 1) },
            onNext = { callbacks.showYear(state.year + 1) },
            modifier = Modifier.testTag(CalendarTags.HEADER),
        )
        Spacer(Modifier.height(4.dp))
        Column(Modifier.fillMaxWidth().border(1.dp, colors.paneBorder).background(colors.contentPane).padding(4.dp)) {
            (0 until 3).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    (1..4).forEach { col ->
                        val month = YearMonth.of(state.year, row * 4 + col)
                        val isCurrent = month == YearMonth.from(state.today)
                        val isShown = month == state.month
                        Box(
                            Modifier
                                .weight(1f)
                                .heightIn(min = if (LocalCompactHeight.current) 44.dp else 64.dp)
                                .padding(2.dp)
                                .drawBehind {
                                    val corner = 3.dp.toPx()
                                    if (isShown) drawSelectionPublic(colors.selectionTop, colors.selectionBottom, colors.selectionBorder, corner, 1f)
                                    if (isCurrent) drawRoundRect(colors.accent, cornerRadius = CornerRadius(corner), style = Stroke(2 * density))
                                }
                                .clip(AeroShapes.Control)
                                .clickable(role = Role.Button) { callbacks.showMonth(month) }
                                .semantics {
                                    contentDescription = DateTimeFormatter.ofPattern("LLLL yyyy", locale).format(month)
                                    selected = isShown
                                }
                                .testTag(CalendarTags.month(month)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(month.month.getDisplayName(TextStyle.SHORT_STANDALONE, locale), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AgendaHeader(state: CalendarUiState, callbacks: CalendarCallbacks) {
    val context = LocalContext.current
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            fullDate(context).format(state.selected),
            style = AeroTheme.typography.heading,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        AeroLink(stringResource(R.string.calendar_open_day), { callbacks.openDay(state.selected) })
    }
}

@Composable
fun AgendaRow(
    o: Occurrence,
    day: LocalDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    linkedTask: Task? = null,
    onOpenTask: (Task) -> Unit = {},
) {
    val context = LocalContext.current
    val colors = AeroTheme.colors
    val time = formatOnDay(context, o, day)
    ExplorerListItem(onClick = onClick, modifier = modifier.padding(horizontal = 8.dp).testTag("agenda_${o.event.id}")) {
        Box(Modifier.size(width = 5.dp, height = 36.dp).clip(AeroShapes.Small).background(Color(o.event.color)))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (linkedTask?.completed == true) {
                    Icon(AeroIcons.Check, stringResource(R.string.cd_task_done), Modifier.size(14.dp), tint = DoneGreen(colors.isDark))
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    o.event.title.ifBlank { stringResource(R.string.event_untitled) },
                    style = AeroTheme.typography.bodyStrong,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val parts = listOf(time, o.event.location, o.event.external?.calendarName.orEmpty()).filter { it.isNotBlank() }
            val sub = parts.joinToString(" · ")
            Text(sub, style = AeroTheme.typography.small, color = colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (o.event.reminders.isNotEmpty()) {
            Icon(AeroIcons.Bell, stringResource(R.string.cd_has_reminder), Modifier.size(16.dp), tint = Color.Unspecified)
        }
        if (linkedTask != null) {
            val label = stringResource(R.string.cd_open_linked_task_named, linkedTask.title)
            Box(
                Modifier
                    .size(44.dp)
                    .clip(AeroShapes.Control)
                    .clickable(role = Role.Button) { onOpenTask(linkedTask) }
                    .semantics { contentDescription = label }
                    .testTag("agenda_link_${o.event.id}"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(AeroIcons.Link, null, Modifier.size(16.dp), tint = colors.accent)
            }
        }
    }
}

/** Checkmark green for completed linked tasks (≥ 3:1 against the list background in both themes). */
fun DoneGreen(dark: Boolean): Color = if (dark) Color(0xFF7BD389) else Color(0xFF2E7D32)

/** Opens a device-calendar occurrence in the system calendar app (Planner shows them read-only). */
fun openInDeviceCalendar(context: android.content.Context, o: Occurrence) {
    val ref = o.event.external ?: return
    val intent = android.content.Intent(
        android.content.Intent.ACTION_VIEW,
        android.content.ContentUris.withAppendedId(android.provider.CalendarContract.Events.CONTENT_URI, ref.eventId),
    )
        .putExtra(android.provider.CalendarContract.EXTRA_EVENT_BEGIN_TIME, ref.beginMillis)
        .putExtra(android.provider.CalendarContract.EXTRA_EVENT_END_TIME, ref.endMillis)
        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (_: android.content.ActivityNotFoundException) {
        android.widget.Toast.makeText(context, R.string.device_calendar_no_app, android.widget.Toast.LENGTH_SHORT).show()
    }
}

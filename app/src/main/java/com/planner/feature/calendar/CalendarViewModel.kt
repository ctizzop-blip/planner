package com.planner.feature.calendar

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.planner.data.device.DeviceCalendarRepository
import com.planner.data.repo.EventRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import com.planner.data.repo.TaskRepository
import com.planner.domain.tasks.Task
import com.planner.data.settings.SettingsRepository
import com.planner.domain.calendar.Event
import com.planner.domain.calendar.Occurrence
import com.planner.domain.calendar.Recurrence
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject

/** One square of the month grid. [markers] are the colors of up to three events that day. */
data class MonthCell(
    val date: LocalDate,
    val inMonth: Boolean,
    val markers: List<Int>,
    val more: Boolean,
)

data class CalendarUiState(
    val month: YearMonth,
    val selected: LocalDate,
    val today: LocalDate,
    val firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
    /** True while the header is zoomed out to the 12-month grid. */
    val zoomedOut: Boolean = false,
    val year: Int = month.year,
    val weeks: List<List<MonthCell>> = emptyList(),
    val agenda: List<Occurrence> = emptyList(),
    /** Whether any event has a reminder (drives the notification permission prompt). */
    val hasReminders: Boolean = false,
    /** Tasks linked to events, by task id (for link badges and checkmarks). */
    val linkedTasks: Map<Long, Task> = emptyMap(),
    val loaded: Boolean = false,
)

const val MAX_MARKERS = 3

/** Builds the 6×7 grid for [month], marking days that have occurrences. Pure, for tests. */
fun buildMonth(month: YearMonth, firstDayOfWeek: DayOfWeek, events: List<Event>, zone: ZoneId): List<List<MonthCell>> {
    val first = month.atDay(1)
    val lead = ((first.dayOfWeek.value - firstDayOfWeek.value) + 7) % 7
    val gridStart = first.minusDays(lead.toLong())
    val gridEnd = gridStart.plusDays(42)
    val byDay = HashMap<LocalDate, MutableList<Occurrence>>()
    events.forEach { e ->
        Recurrence.between(e, gridStart, gridEnd, zone).forEach { o ->
            o.dates().forEach { d -> if (!d.isBefore(gridStart) && d.isBefore(gridEnd)) byDay.getOrPut(d) { ArrayList() } += o }
        }
    }
    return (0 until 6).map { w ->
        (0 until 7).map { d ->
            val date = gridStart.plusDays((w * 7 + d).toLong())
            val list = byDay[date].orEmpty().sortedWith(compareByDescending<Occurrence> { it.allDay }.thenBy { it.start })
            MonthCell(date, YearMonth.from(date) == month, list.take(MAX_MARKERS).map { it.event.color }, list.size > MAX_MARKERS)
        }
    }
}

@HiltViewModel
class CalendarViewModel @Inject constructor(
    repository: EventRepository,
    tasks: TaskRepository,
    device: DeviceCalendarRepository,
    settings: SettingsRepository,
    private val clock: Clock,
    private val saved: SavedStateHandle,
) : ViewModel() {

    private fun todayNow(): LocalDate = LocalDate.now(clock)

    private val selectedFlow = saved.getStateFlow(KEY_SELECTED, todayNow().toEpochDay())
    private val monthFlow = saved.getStateFlow(KEY_MONTH, YearMonth.from(todayNow()).toString())
    private val zoomFlow = saved.getStateFlow(KEY_ZOOM, false)
    private val yearFlow = saved.getStateFlow(KEY_YEAR, todayNow().year)

    /** Ticks every minute so "today" rolls over at midnight. */
    private val today: Flow<LocalDate> = flow {
        while (true) { emit(todayNow()); delay(60_000) }
    }.distinctUntilChanged()

    private data class Nav(val selected: LocalDate, val month: YearMonth, val zoomed: Boolean, val year: Int)

    private val nav = combine(selectedFlow, monthFlow, zoomFlow, yearFlow) { s, m, z, y ->
        Nav(LocalDate.ofEpochDay(s), YearMonth.parse(m), z, y)
    }

    /**
     * Read-only device events for the visible grid (any first day of week) plus the selected day.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val deviceEvents: Flow<List<Event>> = nav.map { n ->
        val gridFrom = n.month.atDay(1).minusDays(7)
        val gridTo = n.month.atEndOfMonth().plusDays(15)
        minOf(gridFrom, n.selected) to maxOf(gridTo, n.selected.plusDays(1))
    }.distinctUntilChanged().flatMapLatest { (from, to) -> device.observe(from, to, clock.zone) }

    private val allEvents: Flow<Pair<List<Event>, List<Event>>> =
        combine(repository.observeEvents(), deviceEvents) { own, external -> own to external }

    val state: StateFlow<CalendarUiState> = combine(
        allEvents,
        settings.settings.map { it.firstDayOfWeek }.distinctUntilChanged(),
        nav,
        today,
        tasks.observeTasks(),
    ) { (own, external), firstDay, n, today, allTasks ->
        val events = own + external
        val linkedIds = events.mapNotNullTo(HashSet()) { it.linkedTaskId }
        val zone = clock.zone
        CalendarUiState(
            month = n.month,
            selected = n.selected,
            today = today,
            firstDayOfWeek = firstDay,
            zoomedOut = n.zoomed,
            year = n.year,
            weeks = buildMonth(n.month, firstDay, events, zone),
            agenda = Recurrence.on(events, n.selected, zone),
            hasReminders = own.any { it.reminders.isNotEmpty() },
            linkedTasks = allTasks.filter { it.id in linkedIds }.associateBy { it.id },
            loaded = true,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        CalendarUiState(month = YearMonth.from(todayNow()), selected = todayNow(), today = todayNow()),
    )

    fun select(date: LocalDate) {
        saved[KEY_SELECTED] = date.toEpochDay()
        saved[KEY_MONTH] = YearMonth.from(date).toString()
    }

    fun showMonth(month: YearMonth) {
        saved[KEY_MONTH] = month.toString()
        saved[KEY_ZOOM] = false
    }

    fun zoomOut() {
        saved[KEY_YEAR] = YearMonth.parse(monthFlow.value).year
        saved[KEY_ZOOM] = true
    }

    fun showYear(year: Int) { saved[KEY_YEAR] = year }

    fun goToday() {
        select(todayNow())
        saved[KEY_ZOOM] = false
    }

    private companion object {
        const val KEY_SELECTED = "selected"
        const val KEY_MONTH = "month"
        const val KEY_ZOOM = "zoom"
        const val KEY_YEAR = "year"
    }
}

/** For "now" lines and defaults: the current instant, refreshed every minute. */
fun minuteTicker(clock: Clock): Flow<Instant> = flow {
    while (true) {
        val now = clock.instant()
        emit(now)
        delay(60_000 - now.toEpochMilli() % 60_000)
    }
}

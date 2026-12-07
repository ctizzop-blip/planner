package com.planner.feature.calendar

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.planner.domain.calendar.Event
import com.planner.domain.calendar.EventColors
import com.planner.domain.calendar.EventTime
import com.planner.domain.calendar.Repeat
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Resolves editor fields into an [EventTime], or null when the end is before the start.
 * Times are wall-clock times in [zone]; a time inside a DST gap moves forward by the gap.
 */
fun resolveEventTime(
    allDay: Boolean,
    startDate: LocalDate,
    startTime: LocalTime,
    endDate: LocalDate,
    endTime: LocalTime,
    zone: ZoneId,
): EventTime? {
    if (allDay) return if (endDate.isBefore(startDate)) null else EventTime.AllDay(startDate, endDate)
    val start = ZonedDateTime.of(startDate, startTime, zone).toInstant()
    val end = ZonedDateTime.of(endDate, endTime, zone).toInstant()
    return if (end.isBefore(start)) null else EventTime.Timed(start, end, zone)
}

/** Editable copy of an event. Lives in the editor's ViewModel so it survives rotation. */
@Stable
class EventDraft(private val original: Event?, defaults: Defaults) {
    data class Defaults(val date: LocalDate, val hour: Int?, val reminderMinutes: Int?, val zone: ZoneId, val now: LocalDateTime)

    val title = TextFieldState(original?.title.orEmpty())
    val location = TextFieldState(original?.location.orEmpty())
    val notes = TextFieldState(original?.notes.orEmpty())

    /** Zone the times are shown/edited in: the event's own zone, so travelling does not shift it. */
    val zone: ZoneId = (original?.time as? EventTime.Timed)?.zone ?: defaults.zone

    var allDay by mutableStateOf(original?.time is EventTime.AllDay)
    var startDate: LocalDate by mutableStateOf(defaults.date)
    var startTime: LocalTime by mutableStateOf(LocalTime.of(9, 0))
    var endDate: LocalDate by mutableStateOf(defaults.date)
    var endTime: LocalTime by mutableStateOf(LocalTime.of(10, 0))
    var repeat by mutableStateOf(original?.repeat ?: Repeat.NONE)
    var color by mutableIntStateOf(original?.color ?: EventColors.DEFAULT)
    val reminders = mutableStateListOf<Int>()
    /** The linked task's id, applied when the event is saved. */
    var linkedTaskId: Long? by mutableStateOf(original?.linkedTaskId)

    init {
        when (val t = original?.time) {
            is EventTime.Timed -> {
                val s = t.start.atZone(zone); val e = t.end.atZone(zone)
                startDate = s.toLocalDate(); startTime = s.toLocalTime().withSecond(0).withNano(0)
                endDate = e.toLocalDate(); endTime = e.toLocalTime().withSecond(0).withNano(0)
            }
            is EventTime.AllDay -> {
                startDate = t.start; endDate = t.end
            }
            null -> {
                // New: the tapped hour, else the next whole hour today, else 9:00.
                val start = when {
                    defaults.hour != null -> LocalTime.of(defaults.hour, 0)
                    defaults.date == defaults.now.toLocalDate() && defaults.now.hour < 23 -> LocalTime.of(defaults.now.hour + 1, 0)
                    else -> LocalTime.of(9, 0)
                }
                val end = LocalDateTime.of(defaults.date, start).plusHours(1)
                startTime = start; endDate = end.toLocalDate(); endTime = end.toLocalTime()
            }
        }
        reminders += original?.reminders ?: listOfNotNull(defaults.reminderMinutes)
    }

    val isNew get() = original == null
    val time: EventTime? get() = resolveEventTime(allDay, startDate, startTime, endDate, endTime, zone)
    val isValid get() = title.text.isNotBlank() && time != null

    /** Moves the start and keeps the duration, as calendar apps do. */
    fun moveStart(date: LocalDate = startDate, time: LocalTime = startTime) {
        val oldStart = LocalDateTime.of(startDate, startTime)
        val oldEnd = LocalDateTime.of(endDate, endTime)
        val length = Duration.between(oldStart, oldEnd).coerceAtLeast(Duration.ZERO)
        val newEnd = LocalDateTime.of(date, time).plus(length)
        startDate = date; startTime = time
        endDate = newEnd.toLocalDate(); endTime = newEnd.toLocalTime()
    }

    /**
     * Prefills a new event from a task: title, notes and due date. A timed due becomes a one-hour
     * event at that time; a date-only due becomes an all-day event. Links the task.
     */
    fun prefillFrom(task: com.planner.domain.tasks.Task) {
        title.setTextAndPlaceCursorAtEnd(task.title)
        notes.setTextAndPlaceCursorAtEnd(task.notes)
        task.due?.let { due ->
            val local = due.at.atZone(zone)
            if (due.hasTime) {
                allDay = false
                startDate = local.toLocalDate(); startTime = local.toLocalTime().withSecond(0).withNano(0)
                val end = LocalDateTime.of(startDate, startTime).plusHours(1)
                endDate = end.toLocalDate(); endTime = end.toLocalTime()
            } else {
                allDay = true
                startDate = due.at.atZone(due.zone).toLocalDate(); endDate = startDate
            }
        }
        linkedTaskId = task.id
    }

    fun addReminder(minutes: Int) {
        if (minutes !in reminders) { reminders += minutes; reminders.sort() }
    }

    fun toEvent(): Event? {
        val t = time ?: return null
        val base = original ?: Event(title = "", time = t)
        return base.copy(
            title = title.text.toString().trim(),
            location = location.text.toString().trim(),
            notes = notes.text.toString().trim(),
            time = t,
            repeat = repeat,
            color = color,
            reminders = reminders.toList().distinct().sorted(),
            linkedTaskId = linkedTaskId,
        )
    }
}

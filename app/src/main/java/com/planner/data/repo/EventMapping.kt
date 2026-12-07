package com.planner.data.repo

import com.planner.data.db.EventEntity
import com.planner.data.db.EventWithReminders
import com.planner.data.db.ReminderEntity
import com.planner.domain.calendar.Event
import com.planner.domain.calendar.EventTime
import com.planner.domain.calendar.ReminderState
import com.planner.domain.calendar.Repeat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal fun EventWithReminders.toDomain(): Event = event.toDomain(reminders.map { it.minutesBefore }.sorted())

internal fun EventEntity.toDomain(reminders: List<Int>): Event {
    val zone = runCatching { ZoneId.of(zoneId) }.getOrDefault(ZoneId.systemDefault())
    val time = if (allDay) {
        val s = LocalDate.ofEpochDay(startDate ?: 0)
        EventTime.AllDay(s, endDate?.let(LocalDate::ofEpochDay)?.takeIf { !it.isBefore(s) } ?: s)
    } else {
        val s = Instant.ofEpochMilli(startAt ?: 0)
        EventTime.Timed(s, endAt?.let(Instant::ofEpochMilli)?.takeIf { !it.isBefore(s) } ?: s, zone)
    }
    return Event(
        id = id,
        title = title,
        location = location,
        notes = notes,
        color = color,
        time = time,
        repeat = runCatching { Repeat.valueOf(repeat) }.getOrDefault(Repeat.NONE),
        reminders = reminders,
        linkedTaskId = linkedTaskId,
        createdAt = Instant.ofEpochMilli(createdAt),
        updatedAt = Instant.ofEpochMilli(updatedAt),
    )
}

internal fun Event.toEntity(createdAt: Long, updatedAt: Long): EventEntity {
    val t = time
    return EventEntity(
        id = id,
        title = title,
        location = location,
        notes = notes,
        color = color,
        allDay = t is EventTime.AllDay,
        startAt = (t as? EventTime.Timed)?.start?.toEpochMilli(),
        endAt = (t as? EventTime.Timed)?.end?.toEpochMilli(),
        zoneId = (t as? EventTime.Timed)?.zone?.id ?: ZoneId.systemDefault().id,
        startDate = (t as? EventTime.AllDay)?.start?.toEpochDay(),
        endDate = (t as? EventTime.AllDay)?.end?.toEpochDay(),
        repeat = repeat.name,
        linkedTaskId = linkedTaskId,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}

internal fun ReminderEntity.toState() = ReminderState(
    id = id,
    eventId = eventId,
    minutesBefore = minutesBefore,
    snoozedUntil = snoozedUntil?.let(Instant::ofEpochMilli),
    watermark = lastFiredOccurrence?.let(Instant::ofEpochMilli),
)

/** True when the edit changes when occurrences happen (so existing reminder progress no longer applies). */
internal fun EventEntity.scheduleDiffers(other: EventEntity): Boolean =
    allDay != other.allDay || startAt != other.startAt || endAt != other.endAt || zoneId != other.zoneId ||
        startDate != other.startDate || endDate != other.endDate || repeat != other.repeat

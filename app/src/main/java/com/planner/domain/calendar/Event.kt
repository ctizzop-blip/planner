package com.planner.domain.calendar

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class Repeat { NONE, DAILY, WEEKLY, MONTHLY, YEARLY }

/** When an event happens. */
sealed interface EventTime {
    /**
     * A timed event: absolute instants plus the zone it was created in. Recurrence is expanded on
     * the wall clock of [zone], so a weekly 09:00 meeting stays at 09:00 across DST changes.
     */
    data class Timed(val start: Instant, val end: Instant, val zone: ZoneId) : EventTime {
        init { require(!end.isBefore(start)) { "end before start" } }
        val duration: Duration get() = Duration.between(start, end)
    }

    /**
     * An all-day event on floating dates ([end] inclusive). Floating means the same dates are shown
     * in every time zone, so a birthday does not move when you travel.
     */
    data class AllDay(val start: LocalDate, val end: LocalDate) : EventTime {
        init { require(!end.isBefore(start)) { "end before start" } }
    }
}

data class Event(
    val id: Long = 0,
    val title: String,
    val location: String = "",
    val notes: String = "",
    /** ARGB. */
    val color: Int = EventColors.DEFAULT,
    val time: EventTime,
    val repeat: Repeat = Repeat.NONE,
    /** Minutes before each occurrence's start; 0 = at the time of the event. */
    val reminders: List<Int> = emptyList(),
    val linkedTaskId: Long? = null,
    val createdAt: Instant = Instant.EPOCH,
    val updatedAt: Instant = Instant.EPOCH,
    /** Set for read-only occurrences read from the device's calendars (not stored by Planner). */
    val external: ExternalRef? = null,
)

/** Where a device-calendar occurrence came from, so it can be opened in the system calendar app. */
data class ExternalRef(val eventId: Long, val calendarName: String, val beginMillis: Long, val endMillis: Long)

/** Preset event colors (ARGB). Names for accessibility live in strings.xml in the same order. */
object EventColors {
    val ALL: List<Int> = listOf(
        0xFF3C7FB1.toInt(), // blue
        0xFF4E9A3F.toInt(), // green
        0xFFE08A1E.toInt(), // orange
        0xFFC9423B.toInt(), // red
        0xFF7D5BB5.toInt(), // purple
        0xFF2C9C97.toInt(), // teal
        0xFFC75B92.toInt(), // pink
        0xFF6B737C.toInt(), // graphite
    )
    val DEFAULT: Int = ALL.first()
}

package com.planner.domain.calendar

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/**
 * One concrete occurrence of an event, in the viewer's zone. [end] is exclusive. For all-day
 * occurrences [start] is local midnight of the first day and [end] local midnight after the last.
 */
data class Occurrence(
    val event: Event,
    /** 0 for the first occurrence of the series. */
    val index: Int,
    val start: ZonedDateTime,
    val end: ZonedDateTime,
) {
    val allDay: Boolean get() = event.time is EventTime.AllDay

    /** Stable key for this occurrence (used to remember which reminders already fired). */
    val key: Long get() = start.toInstant().toEpochMilli()

    /** Every local date this occurrence touches; a timed event ending exactly at midnight does not touch the next day. */
    fun dates(): List<LocalDate> {
        val first = start.toLocalDate()
        val lastMoment = if (end.isAfter(start)) end.minusNanos(1) else end
        val last = lastMoment.toLocalDate()
        return generateSequence(first) { it.plusDays(1) }.takeWhile { !it.isAfter(last) }.toList()
    }

    fun touches(date: LocalDate): Boolean {
        val dayStart = date.atStartOfDay(start.zone)
        val dayEnd = date.plusDays(1).atStartOfDay(start.zone)
        return if (start == end) !start.isBefore(dayStart) && start.isBefore(dayEnd)
        else start.isBefore(dayEnd) && end.isAfter(dayStart)
    }
}

/** Expands recurring events. Pure java.time, no Android. */
object Recurrence {
    /** Hard stop for runaway loops (≈ 27 years of daily occurrences). */
    private const val MAX_STEPS = 10_000

    private fun unit(repeat: Repeat): ChronoUnit? = when (repeat) {
        Repeat.NONE -> null
        Repeat.DAILY -> ChronoUnit.DAYS
        Repeat.WEEKLY -> ChronoUnit.WEEKS
        Repeat.MONTHLY -> ChronoUnit.MONTHS
        Repeat.YEARLY -> ChronoUnit.YEARS
    }

    /**
     * The [n]th occurrence. Steps are always taken from the first occurrence (not from the previous
     * one), so a monthly event on the 31st is on Feb 28/29 and back on Mar 31. Timed events step on
     * the wall clock of their own zone; a start inside a DST gap moves forward by the gap length.
     */
    fun nth(event: Event, n: Int, viewZone: ZoneId): Occurrence {
        val u = unit(event.repeat)
        return when (val t = event.time) {
            is EventTime.Timed -> {
                val baseLocal = LocalDateTime.ofInstant(t.start, t.zone)
                val local = if (u == null || n == 0) baseLocal else baseLocal.plus(n.toLong(), u)
                val start = ZonedDateTime.of(local, t.zone)
                val end = start.plus(t.duration)
                Occurrence(event, n, start.withZoneSameInstant(viewZone), end.withZoneSameInstant(viewZone))
            }
            is EventTime.AllDay -> {
                val days = ChronoUnit.DAYS.between(t.start, t.end)
                val first = if (u == null || n == 0) t.start else t.start.plus(n.toLong(), u)
                Occurrence(event, n, first.atStartOfDay(viewZone), first.plusDays(days + 1).atStartOfDay(viewZone))
            }
        }
    }

    /** First local date of the series (in the event's own zone for timed events). */
    private fun anchorDate(event: Event): LocalDate = when (val t = event.time) {
        is EventTime.Timed -> LocalDateTime.ofInstant(t.start, t.zone).toLocalDate()
        is EventTime.AllDay -> t.start
    }

    /** A safe index to start scanning from so that no occurrence touching [date] or later is skipped. */
    private fun startIndex(event: Event, date: LocalDate): Int {
        val u = unit(event.repeat) ?: return 0
        val anchor = anchorDate(event)
        if (!date.isAfter(anchor)) return 0
        val spanDays = when (val t = event.time) {
            is EventTime.Timed -> t.duration.toDays() + 2
            is EventTime.AllDay -> ChronoUnit.DAYS.between(t.start, t.end) + 1
        }
        // Back off by the event's span (plus a margin for zone offsets) before measuring.
        val from = date.minusDays(spanDays + 1)
        val steps = u.between(anchor, from)
        return (steps - 1).coerceIn(0, Int.MAX_VALUE.toLong()).toInt()
    }

    /** Occurrences touching any local date in [from, toExclusive) in [viewZone], in start order. */
    fun between(event: Event, from: LocalDate, toExclusive: LocalDate, viewZone: ZoneId): List<Occurrence> {
        val rangeStart = from.atStartOfDay(viewZone)
        val rangeEnd = toExclusive.atStartOfDay(viewZone)
        val out = ArrayList<Occurrence>()
        if (event.repeat == Repeat.NONE) {
            val o = nth(event, 0, viewZone)
            if (overlaps(o, rangeStart, rangeEnd)) out += o
            return out
        }
        var n = startIndex(event, from)
        var steps = 0
        while (steps++ < MAX_STEPS) {
            val o = nth(event, n, viewZone)
            if (!o.start.isBefore(rangeEnd)) break
            if (overlaps(o, rangeStart, rangeEnd)) out += o
            n++
        }
        return out
    }

    /** Occurrences of all [events] touching [date], all-day first, then by start time. */
    fun on(events: List<Event>, date: LocalDate, viewZone: ZoneId): List<Occurrence> =
        events.flatMap { between(it, date, date.plusDays(1), viewZone) }
            .sortedWith(compareByDescending<Occurrence> { it.allDay }.thenBy { it.start }.thenBy { it.event.title })

    /** The first occurrence starting strictly after [after], or null when the series is over (or empty). */
    fun firstStartingAfter(event: Event, after: Instant, viewZone: ZoneId): Occurrence? {
        if (event.repeat == Repeat.NONE) {
            return nth(event, 0, viewZone).takeIf { it.start.toInstant().isAfter(after) }
        }
        var n = startIndex(event, after.atZone(viewZone).toLocalDate())
        var steps = 0
        while (steps++ < MAX_STEPS) {
            val o = nth(event, n, viewZone)
            if (o.start.toInstant().isAfter(after)) return o
            n++
        }
        return null
    }

    private fun overlaps(o: Occurrence, start: ZonedDateTime, end: ZonedDateTime): Boolean =
        if (o.start == o.end) !o.start.isBefore(start) && o.start.isBefore(end)
        else o.start.isBefore(end) && o.end.isAfter(start)
}

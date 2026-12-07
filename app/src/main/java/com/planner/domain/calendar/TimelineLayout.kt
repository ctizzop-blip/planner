package com.planner.domain.calendar

import java.time.LocalDate
import java.time.ZonedDateTime

/** A timed occurrence clipped to one day, positioned in minutes from local midnight. */
data class TimelineBlock(
    val occurrence: Occurrence,
    val startMinute: Int,
    val endMinute: Int,
    val column: Int,
    val columns: Int,
    /** True when the occurrence continues from the previous day / into the next day. */
    val continuesBefore: Boolean,
    val continuesAfter: Boolean,
)

object TimelineLayout {
    const val MINUTES_PER_DAY = 24 * 60

    /** Shortest block drawn, so 0-minute events stay tappable. */
    const val MIN_BLOCK_MINUTES = 30

    private fun minuteOfDay(t: ZonedDateTime, date: LocalDate): Int {
        val d = t.toLocalDate()
        return when {
            d.isBefore(date) -> 0
            d.isAfter(date) -> MINUTES_PER_DAY
            else -> t.hour * 60 + t.minute
        }
    }

    /**
     * Lays out timed occurrences on [date]: events spanning midnight are clipped to the day, and
     * overlapping events share the width in side-by-side columns (greedy, per overlap cluster).
     * Positions use the local wall clock, so on DST days the timeline still reads 00:00–24:00.
     */
    fun layout(occurrences: List<Occurrence>, date: LocalDate): List<TimelineBlock> {
        data class Item(val o: Occurrence, val s: Int, val e: Int, val before: Boolean, val after: Boolean)

        val items = occurrences.filter { !it.allDay && it.touches(date) }.map { o ->
            val s = minuteOfDay(o.start, date)
            val rawEnd = minuteOfDay(o.end, date)
            val e = maxOf(rawEnd, s + MIN_BLOCK_MINUTES).coerceAtMost(MINUTES_PER_DAY)
            val sAdj = minOf(s, e - MIN_BLOCK_MINUTES).coerceAtLeast(0)
            Item(o, sAdj, e, o.start.toLocalDate().isBefore(date), o.end.isAfter(date.plusDays(1).atStartOfDay(o.end.zone)))
        }.sortedWith(compareBy<Item> { it.s }.thenByDescending { it.e }.thenBy { it.o.event.id })

        val result = ArrayList<TimelineBlock>()
        var cluster = ArrayList<Pair<Item, Int>>()
        var clusterEnd = -1
        val columnEnds = ArrayList<Int>()

        fun flush() {
            val count = columnEnds.size.coerceAtLeast(1)
            cluster.forEach { (it, col) -> result += TimelineBlock(it.o, it.s, it.e, col, count, it.before, it.after) }
            cluster = ArrayList()
            columnEnds.clear()
        }

        for (item in items) {
            if (item.s >= clusterEnd && cluster.isNotEmpty()) flush()
            var col = columnEnds.indexOfFirst { it <= item.s }
            if (col < 0) { col = columnEnds.size; columnEnds += item.e } else columnEnds[col] = item.e
            cluster += item to col
            clusterEnd = maxOf(clusterEnd, item.e)
        }
        if (cluster.isNotEmpty()) flush()
        return result
    }
}

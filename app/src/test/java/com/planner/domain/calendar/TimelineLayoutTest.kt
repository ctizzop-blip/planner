package com.planner.domain.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

class TimelineLayoutTest {
    private val zone = ZoneId.of("UTC")
    private val day = LocalDate.of(2026, 6, 5)

    private fun occ(id: Long, h: Int, m: Int, minutes: Long, date: LocalDate = day): Occurrence {
        val s = ZonedDateTime.of(LocalDateTime.of(date.year, date.month, date.dayOfMonth, h, m), zone).toInstant()
        val e = Event(id = id, title = "e$id", time = EventTime.Timed(s, s.plusSeconds(minutes * 60), zone))
        return Recurrence.nth(e, 0, zone)
    }

    @Test fun separateEventsUseFullWidth() {
        val blocks = TimelineLayout.layout(listOf(occ(1, 9, 0, 60), occ(2, 11, 0, 60)), day)
        assertTrue(blocks.all { it.columns == 1 && it.column == 0 })
    }

    @Test fun overlappingEventsShareColumns() {
        val blocks = TimelineLayout.layout(listOf(occ(1, 9, 0, 120), occ(2, 9, 30, 60), occ(3, 10, 30, 60)), day)
            .associateBy { it.occurrence.event.id }
        assertEquals(2, blocks.getValue(1).columns)
        assertEquals(0, blocks.getValue(1).column)
        assertEquals(1, blocks.getValue(2).column)
        // Event 3 reuses column 1 once event 2 has ended.
        assertEquals(1, blocks.getValue(3).column)
    }

    @Test fun midnightSpanningEventIsClipped() {
        val o = occ(1, 22, 0, 240)
        val first = TimelineLayout.layout(listOf(o), day).single()
        assertEquals(22 * 60, first.startMinute)
        assertEquals(24 * 60, first.endMinute)
        assertTrue(first.continuesAfter)
        val second = TimelineLayout.layout(listOf(o), day.plusDays(1)).single()
        assertEquals(0, second.startMinute)
        assertEquals(120, second.endMinute)
        assertTrue(second.continuesBefore)
    }

    @Test fun zeroLengthEventsGetAMinimumHeight() {
        val b = TimelineLayout.layout(listOf(occ(1, 23, 50, 0)), day).single()
        assertEquals(TimelineLayout.MIN_BLOCK_MINUTES, b.endMinute - b.startMinute)
        assertEquals(24 * 60, b.endMinute)
    }
}

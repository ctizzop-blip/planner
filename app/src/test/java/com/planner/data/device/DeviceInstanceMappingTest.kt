package com.planner.data.device

import com.planner.domain.calendar.EventTime
import com.planner.domain.calendar.Recurrence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class DeviceInstanceMappingTest {
    private val la = ZoneId.of("America/Los_Angeles")

    private fun row(begin: String, end: String, allDay: Boolean) = DeviceInstanceRow(
        instanceId = 42, eventId = 7, title = "Holiday", location = null,
        begin = Instant.parse(begin).toEpochMilli(), end = Instant.parse(end).toEpochMilli(),
        allDay = allDay, color = null, calendarName = "Work",
    )

    @Test fun allDayInstancesKeepTheirDatesInAnyZone() {
        // Providers store all-day instances as UTC midnights; in Los Angeles that is the previous evening.
        val e = row("2026-07-04T00:00:00Z", "2026-07-05T00:00:00Z", allDay = true).toEvent(la)
        assertEquals(EventTime.AllDay(LocalDate.of(2026, 7, 4), LocalDate.of(2026, 7, 4)), e.time)
        assertEquals(listOf(LocalDate.of(2026, 7, 4)), Recurrence.nth(e, 0, la).dates())
    }

    @Test fun multiDayAllDayUsesExclusiveEnd() {
        val e = row("2026-07-04T00:00:00Z", "2026-07-07T00:00:00Z", allDay = true).toEvent(la)
        assertEquals(EventTime.AllDay(LocalDate.of(2026, 7, 4), LocalDate.of(2026, 7, 6)), e.time)
    }

    @Test fun timedInstanceIsReadOnlyWithNegativeId() {
        val e = row("2026-07-04T16:00:00Z", "2026-07-04T17:00:00Z", allDay = false).toEvent(la)
        assertTrue(e.id < 0)
        assertEquals(7L, e.external!!.eventId)
        assertEquals("Work", e.external!!.calendarName)
        assertTrue(e.reminders.isEmpty())
        val t = e.time as EventTime.Timed
        assertEquals(3600, t.duration.seconds)
    }

    @Test fun endBeforeBeginIsClamped() {
        val e = row("2026-07-04T16:00:00Z", "2026-07-04T15:00:00Z", allDay = false).toEvent(la)
        assertEquals(0, (e.time as EventTime.Timed).duration.seconds)
    }
}

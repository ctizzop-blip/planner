package com.planner.feature.calendar

import com.planner.domain.calendar.Event
import com.planner.domain.calendar.EventTime
import com.planner.domain.calendar.Repeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId

class CalendarLogicTest {
    private val zone = ZoneId.of("Europe/London")

    @Test fun monthGridStartsOnConfiguredWeekday() {
        val weeks = buildMonth(YearMonth.of(2026, 12), DayOfWeek.SUNDAY, emptyList(), zone)
        assertEquals(6, weeks.size)
        assertEquals(LocalDate.of(2026, 11, 29), weeks[0][0].date)
        assertFalse(weeks[0][0].inMonth)
        val monday = buildMonth(YearMonth.of(2026, 12), DayOfWeek.MONDAY, emptyList(), zone)
        assertEquals(LocalDate.of(2026, 11, 30), monday[0][0].date)
    }

    @Test fun markersShowUpToThreeEventsPerDay() {
        val d = LocalDate.of(2026, 12, 10)
        val events = (1..5).map { Event(id = it.toLong(), title = "e$it", color = it, time = EventTime.AllDay(d, d)) }
        val cell = buildMonth(YearMonth.of(2026, 12), DayOfWeek.MONDAY, events, zone).flatten().single { it.date == d }
        assertEquals(3, cell.markers.size)
        assertTrue(cell.more)
    }

    @Test fun repeatingEventMarksEveryWeek() {
        val d = LocalDate.of(2026, 12, 1)
        val e = Event(id = 1, title = "w", time = EventTime.AllDay(d, d), repeat = Repeat.WEEKLY)
        val marked = buildMonth(YearMonth.of(2026, 12), DayOfWeek.MONDAY, listOf(e), zone).flatten()
            .filter { it.inMonth && it.markers.isNotEmpty() }.map { it.date.dayOfMonth }
        assertEquals(listOf(1, 8, 15, 22, 29), marked)
    }

    @Test fun resolveRejectsEndBeforeStart() {
        val d = LocalDate.of(2026, 12, 10)
        assertNull(resolveEventTime(false, d, LocalTime.of(10, 0), d, LocalTime.of(9, 0), zone))
        assertNull(resolveEventTime(true, d, LocalTime.MIDNIGHT, d.minusDays(1), LocalTime.MIDNIGHT, zone))
        assertNotNull(resolveEventTime(false, d, LocalTime.of(10, 0), d, LocalTime.of(10, 0), zone))
    }

    @Test fun resolveSpansMidnight() {
        val d = LocalDate.of(2026, 12, 10)
        val t = resolveEventTime(false, d, LocalTime.of(22, 0), d.plusDays(1), LocalTime.of(2, 0), zone) as EventTime.Timed
        assertEquals(4, t.duration.toHours())
    }

    @Test fun resolveAcrossFallBackCountsTheExtraHour() {
        // UK clocks go back on 2026-10-25 at 02:00.
        val d = LocalDate.of(2026, 10, 25)
        val t = resolveEventTime(false, d, LocalTime.of(0, 0), d, LocalTime.of(4, 0), zone) as EventTime.Timed
        assertEquals(5, t.duration.toHours())
    }
}

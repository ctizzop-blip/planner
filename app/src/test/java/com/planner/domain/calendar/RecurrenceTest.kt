package com.planner.domain.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class RecurrenceTest {
    private val ny = ZoneId.of("America/New_York")
    private val berlin = ZoneId.of("Europe/Berlin")
    private val tokyo = ZoneId.of("Asia/Tokyo")

    private fun timed(start: LocalDateTime, minutes: Long, zone: ZoneId = ny, repeat: Repeat = Repeat.NONE): Event {
        val s = ZonedDateTime.of(start, zone).toInstant()
        return Event(id = 1, title = "e", time = EventTime.Timed(s, s.plusSeconds(minutes * 60), zone), repeat = repeat)
    }

    private fun allDay(start: LocalDate, end: LocalDate = start, repeat: Repeat = Repeat.NONE) =
        Event(id = 2, title = "a", time = EventTime.AllDay(start, end), repeat = repeat)

    @Test fun weeklyMeetingKeepsWallClockTimeAcrossSpringForward() {
        // 2026-03-08 is the US spring-forward day.
        val e = timed(LocalDateTime.of(2026, 3, 2, 9, 0), 60, repeat = Repeat.WEEKLY)
        val occ = Recurrence.between(e, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 20), ny)
        assertEquals(3, occ.size)
        occ.forEach { assertEquals(LocalTime.of(9, 0), it.start.toLocalTime()) }
        // Absolute spacing across the change is 7 days minus one hour.
        assertEquals(167, java.time.Duration.between(occ[0].start, occ[1].start).toHours())
    }

    @Test fun dailyEventInsideDstGapMovesForward() {
        val e = timed(LocalDateTime.of(2026, 3, 6, 2, 30), 30, repeat = Repeat.DAILY)
        val gapDay = Recurrence.between(e, LocalDate.of(2026, 3, 8), LocalDate.of(2026, 3, 9), ny).single()
        assertEquals(LocalTime.of(3, 30), gapDay.start.toLocalTime())
        val next = Recurrence.between(e, LocalDate.of(2026, 3, 9), LocalDate.of(2026, 3, 10), ny).single()
        assertEquals(LocalTime.of(2, 30), next.start.toLocalTime())
    }

    @Test fun monthlyOn31stClampsAndRecovers() {
        val e = timed(LocalDateTime.of(2026, 1, 31, 10, 0), 60, repeat = Repeat.MONTHLY)
        val days = Recurrence.between(e, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 5, 1), ny).map { it.start.toLocalDate() }
        assertEquals(listOf(LocalDate.of(2026, 1, 31), LocalDate.of(2026, 2, 28), LocalDate.of(2026, 3, 31), LocalDate.of(2026, 4, 30)), days)
    }

    @Test fun yearlyOnLeapDay() {
        val e = allDay(LocalDate.of(2024, 2, 29), repeat = Repeat.YEARLY)
        assertEquals(LocalDate.of(2025, 2, 28), Recurrence.nth(e, 1, ny).start.toLocalDate())
        assertEquals(LocalDate.of(2028, 2, 29), Recurrence.nth(e, 4, ny).start.toLocalDate())
    }

    @Test fun eventSpanningMidnightTouchesBothDays() {
        val e = timed(LocalDateTime.of(2026, 6, 5, 22, 0), 180)
        val o = Recurrence.nth(e, 0, ny)
        assertEquals(listOf(LocalDate.of(2026, 6, 5), LocalDate.of(2026, 6, 6)), o.dates())
        assertEquals(1, Recurrence.on(listOf(e), LocalDate.of(2026, 6, 6), ny).size)
        assertTrue(Recurrence.on(listOf(e), LocalDate.of(2026, 6, 7), ny).isEmpty())
    }

    @Test fun eventEndingAtMidnightDoesNotTouchNextDay() {
        val e = timed(LocalDateTime.of(2026, 6, 5, 23, 0), 60)
        assertEquals(listOf(LocalDate.of(2026, 6, 5)), Recurrence.nth(e, 0, ny).dates())
    }

    @Test fun allDayEventsAreFloatingAcrossZones() {
        val e = allDay(LocalDate.of(2026, 7, 4), LocalDate.of(2026, 7, 5))
        for (zone in listOf(ny, berlin, tokyo)) {
            val o = Recurrence.nth(e, 0, zone)
            assertEquals(listOf(LocalDate.of(2026, 7, 4), LocalDate.of(2026, 7, 5)), o.dates())
        }
    }

    @Test fun timedEventsShiftWhenViewedFromAnotherZone() {
        val e = timed(LocalDateTime.of(2026, 7, 1, 20, 0), 60, zone = ny)
        val inTokyo = Recurrence.nth(e, 0, tokyo)
        assertEquals(LocalDateTime.of(2026, 7, 2, 9, 0), inTokyo.start.toLocalDateTime())
    }

    @Test fun firstStartingAfterSkipsFarAheadEfficiently() {
        val e = timed(LocalDateTime.of(2000, 1, 1, 8, 0), 30, repeat = Repeat.DAILY)
        val after = ZonedDateTime.of(2026, 5, 10, 8, 0, 0, 0, ny).toInstant()
        val next = Recurrence.firstStartingAfter(e, after, ny)!!
        assertEquals(LocalDateTime.of(2026, 5, 11, 8, 0), next.start.toLocalDateTime())
    }

    @Test fun nonRepeatingEventInThePastHasNoNextOccurrence() {
        val e = timed(LocalDateTime.of(2026, 1, 1, 8, 0), 30)
        assertNull(Recurrence.firstStartingAfter(e, ZonedDateTime.of(2026, 2, 1, 0, 0, 0, 0, ny).toInstant(), ny))
    }

    @Test fun multiDayRepeatingAllDayEventCaughtFromItsMiddle() {
        val e = allDay(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 3), repeat = Repeat.WEEKLY)
        val occ = Recurrence.between(e, LocalDate.of(2026, 1, 10), LocalDate.of(2026, 1, 11), ny)
        assertEquals(LocalDate.of(2026, 1, 8), occ.single().start.toLocalDate())
    }

    @Test fun agendaPutsAllDayFirstThenByStart() {
        val late = timed(LocalDateTime.of(2026, 6, 5, 15, 0), 30).copy(id = 10, title = "late")
        val early = timed(LocalDateTime.of(2026, 6, 5, 9, 0), 30).copy(id = 11, title = "early")
        val day = allDay(LocalDate.of(2026, 6, 5)).copy(id = 12, title = "day")
        val titles = Recurrence.on(listOf(late, early, day), LocalDate.of(2026, 6, 5), ny).map { it.event.title }
        assertEquals(listOf("day", "early", "late"), titles)
    }
}

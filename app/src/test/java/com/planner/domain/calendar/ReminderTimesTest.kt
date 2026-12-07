package com.planner.domain.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderTimesTest {
    private val zone = ZoneId.of("Europe/Berlin")
    private fun at(y: Int, m: Int, d: Int, h: Int, min: Int = 0): Instant = ZonedDateTime.of(y, m, d, h, min, 0, 0, zone).toInstant()

    private fun event(start: Instant, repeat: Repeat = Repeat.NONE) =
        Event(id = 7, title = "Dentist", time = EventTime.Timed(start, start.plusSeconds(3600), zone), repeat = repeat)

    private fun reminder(minutes: Int, watermark: Instant? = null, snoozed: Instant? = null) =
        ReminderState(id = 3, eventId = 7, minutesBefore = minutes, snoozedUntil = snoozed, watermark = watermark)

    @Test fun firesMinutesBeforeStart() {
        val start = at(2026, 5, 4, 10)
        val t = ReminderTimes.next(event(start), reminder(15), now = at(2026, 5, 4, 8), zone)!!
        assertEquals(at(2026, 5, 4, 9, 45), t.at)
        assertEquals(start.toEpochMilli(), t.occurrenceKey)
    }

    @Test fun oneDayBeforeAcrossDstUsesAbsoluteMinutes() {
        // Europe/Berlin springs forward on 2026-03-29: "1 day before" a 10:00 event is 09:00 local the day before.
        val start = at(2026, 3, 29, 10)
        val t = ReminderTimes.next(event(start), reminder(1440), now = at(2026, 3, 1, 0), zone)!!
        assertEquals(LocalDateTime.of(2026, 3, 28, 9, 0), t.at.atZone(zone).toLocalDateTime())
    }

    @Test fun missedReminderFiresNowWhileEventHasNotLongStarted() {
        val start = at(2026, 5, 4, 10)
        val now = at(2026, 5, 4, 10, 3)
        val t = ReminderTimes.next(event(start), reminder(30), now, zone)!!
        assertEquals(now, t.at)
    }

    @Test fun tooLateReminderIsDropped() {
        val start = at(2026, 5, 4, 10)
        assertNull(ReminderTimes.next(event(start), reminder(30), now = at(2026, 5, 4, 10, 30), zone))
    }

    @Test fun watermarkSkipsOccurrenceThatAlreadyFired() {
        val start = at(2026, 5, 4, 10)
        val e = event(start, Repeat.DAILY)
        val t = ReminderTimes.next(e, reminder(15, watermark = start), now = at(2026, 5, 4, 9, 46), zone)!!
        assertEquals(at(2026, 5, 5, 9, 45), t.at)
    }

    @Test fun newReminderDoesNotFireForOccurrenceInProgress() {
        // Created at 10:02 (watermark) while the 10:00 occurrence is running.
        val start = at(2026, 5, 4, 10)
        val now = at(2026, 5, 4, 10, 2)
        val t = ReminderTimes.next(event(start, Repeat.WEEKLY), reminder(0, watermark = now), now, zone)!!
        assertEquals(at(2026, 5, 11, 10), t.at)
    }

    @Test fun snoozeWinsOverNextOccurrence() {
        val start = at(2026, 5, 4, 10)
        val now = at(2026, 5, 4, 9, 50)
        val snoozeUntil = now.plus(ReminderTimes.SNOOZE)
        val t = ReminderTimes.next(event(start, Repeat.DAILY), reminder(15, watermark = start, snoozed = snoozeUntil), now, zone)!!
        assertTrue(t.snoozed)
        assertEquals(snoozeUntil, t.at)
        assertEquals(start.toEpochMilli(), t.occurrenceKey)
    }

    @Test fun staleSnoozeIsIgnored() {
        val start = at(2026, 5, 4, 10)
        val t = ReminderTimes.next(
            event(start, Repeat.DAILY),
            reminder(15, watermark = start, snoozed = at(2026, 5, 4, 9, 55)),
            now = at(2026, 5, 4, 12),
            zone,
        )!!
        assertEquals(at(2026, 5, 5, 9, 45), t.at)
    }

    @Test fun allDayReminderIsRelativeToLocalMidnight() {
        val e = Event(id = 8, title = "Birthday", time = EventTime.AllDay(LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 1)))
        val t = ReminderTimes.next(e, reminder(60), now = at(2026, 7, 1, 0), zone)!!
        assertEquals(LocalDateTime.of(2026, 7, 31, 23, 0), t.at.atZone(zone).toLocalDateTime())
    }

    @Test fun finishedSeriesHasNoTrigger() {
        assertNull(ReminderTimes.next(event(at(2026, 1, 1, 10)), reminder(5), now = at(2026, 2, 1, 0), zone))
    }
}

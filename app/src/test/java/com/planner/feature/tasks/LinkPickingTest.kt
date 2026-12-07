package com.planner.feature.tasks

import com.planner.domain.calendar.Event
import com.planner.domain.calendar.EventTime
import com.planner.domain.calendar.Repeat
import com.planner.domain.tasks.Quadrant
import com.planner.domain.tasks.Task
import com.planner.feature.calendar.tasksForPicking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

class LinkPickingTest {
    private val now = Instant.parse("2026-06-10T12:00:00Z")

    private fun event(id: Long, start: String, repeat: Repeat = Repeat.NONE): Event {
        val s = Instant.parse(start)
        return Event(id = id, title = "e$id", time = EventTime.Timed(s, s.plusSeconds(3600), ZoneOffset.UTC), repeat = repeat)
    }

    @Test fun upcomingSoonestFirstThenPastMostRecentFirst() {
        val events = listOf(
            event(1, "2026-06-20T09:00:00Z"),
            event(2, "2026-06-01T09:00:00Z"),
            event(3, "2026-06-11T09:00:00Z"),
            event(4, "2026-05-01T09:00:00Z"),
            event(5, "2026-01-05T08:00:00Z", Repeat.DAILY),
        )
        val choices = eventChoices(events, now, ZoneOffset.UTC)
        assertEquals(listOf(5L, 3L, 1L, 2L, 4L), choices.map { it.event.id })
        assertTrue(choices.first().upcoming)
        // The daily event is offered at its next occurrence, tomorrow 08:00.
        assertEquals(Instant.parse("2026-06-11T08:00:00Z"), choices.first().shown.start.toInstant())
        assertFalse(choices.last().upcoming)
    }

    @Test fun taskPickerListsOpenTasksByQuadrantThenCompleted() {
        val tasks = listOf(
            Task(id = 1, title = "done", quadrant = Quadrant.DO, completed = true),
            Task(id = 2, title = "eliminate", quadrant = Quadrant.ELIMINATE),
            Task(id = 3, title = "do", quadrant = Quadrant.DO),
            Task(id = 4, title = "schedule", quadrant = Quadrant.SCHEDULE),
        )
        assertEquals(listOf(3L, 4L, 2L, 1L), tasksForPicking(tasks).map { it.id })
    }
}

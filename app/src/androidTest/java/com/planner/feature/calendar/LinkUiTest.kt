package com.planner.feature.calendar

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.planner.R
import com.planner.domain.calendar.Event
import com.planner.domain.calendar.EventTime
import com.planner.domain.calendar.Recurrence
import com.planner.domain.tasks.Quadrant
import com.planner.domain.tasks.Task
import com.planner.feature.tasks.EventPickerDialog
import com.planner.feature.tasks.eventChoices
import com.planner.ui.theme.AeroTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class LinkUiTest {
    @get:Rule val compose = createComposeRule()
    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext
    private val zone = ZoneId.systemDefault()
    private val day = LocalDate.of(2026, 12, 7)
    private val task = Task(id = 9, title = "Write agenda", quadrant = Quadrant.SCHEDULE, completed = true, linkedEventId = 5)

    private val event = run {
        val s = ZonedDateTime.of(LocalDateTime.of(day, LocalTime.of(10, 0)), zone).toInstant()
        Event(id = 5, title = "Team sync", time = EventTime.Timed(s, s.plusSeconds(3600), zone), linkedTaskId = 9)
    }

    @Test fun agendaShowsCheckmarkAndBadgeOpensTask() {
        var opened: Task? = null
        val o = Recurrence.on(listOf(event), day, zone).single()
        compose.setContent { AeroTheme(darkTheme = false) { AgendaRow(o, day, onClick = {}, linkedTask = task, onOpenTask = { opened = it }) } }
        compose.onNodeWithContentDescription(ctx.getString(R.string.cd_task_done)).assertExists()
        compose.onNodeWithTag("agenda_link_5").performClick()
        assertEquals(task, opened)
    }

    @Test fun editorShowsLinkedTaskAndCanUnlink() {
        val draft = EventDraft(event, EventDraft.Defaults(day, null, null, zone, LocalDateTime.of(day, LocalTime.NOON)))
        var completed: Boolean? = null
        compose.setContent {
            AeroTheme(darkTheme = false) {
                EventEditorContent(
                    draft, DayOfWeek.MONDAY, day, onSave = {}, onDelete = {}, onCancel = {},
                    tasks = listOf(task), eventId = 5,
                    linkCallbacks = TaskLinkCallbacks(setTaskCompleted = { _, c -> completed = c }),
                )
            }
        }
        compose.onNodeWithTag(LinkTags.LINKED_TASK).performScrollTo().assertExists()
        compose.onNodeWithText("Write agenda").assertExists()
        compose.onNodeWithTag(LinkTags.UNLINK).performClick()
        compose.runOnIdle { assertNull(draft.linkedTaskId) }
        compose.onNodeWithTag(LinkTags.LINK_TASK).performScrollTo().assertExists()
        assertNull(completed)
    }

    @Test fun eventPickerReportsChoice() {
        var picked: Long? = null
        val choices = eventChoices(listOf(event), Instant.parse("2026-12-01T00:00:00Z"), zone)
        compose.setContent {
            AeroTheme(darkTheme = false) { EventPickerDialog(task.copy(linkedEventId = null), choices, onPick = { picked = it }, onDismiss = {}) }
        }
        compose.onNodeWithTag("pick_event_5").performClick()
        assertEquals(5L, picked)
    }

    @Test fun newEventFromTaskIsPrefilledAndLinked() {
        val due = ZonedDateTime.of(LocalDateTime.of(day, LocalTime.of(15, 30)), zone).toInstant()
        val t = Task(id = 3, title = "Dentist", notes = "Bring card", quadrant = Quadrant.DO, due = com.planner.domain.tasks.Due(due, zone, true))
        compose.runOnIdle {
            val draft = EventDraft(null, EventDraft.Defaults(day, null, 15, zone, LocalDateTime.of(day, LocalTime.NOON)))
            draft.prefillFrom(t)
            val e = draft.toEvent()!!
            assertEquals("Dentist", e.title)
            assertEquals("Bring card", e.notes)
            assertEquals(3L, e.linkedTaskId)
            assertEquals(due, (e.time as EventTime.Timed).start)
            assertEquals(3600, e.time.duration.seconds)
        }
    }
}

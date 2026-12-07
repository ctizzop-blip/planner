package com.planner.feature.calendar

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import com.planner.R
import com.planner.domain.calendar.Event
import com.planner.domain.calendar.EventTime
import com.planner.domain.calendar.Recurrence
import com.planner.domain.calendar.TimelineLayout
import com.planner.ui.theme.AeroTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime

class CalendarScreensTest {
    @get:Rule val compose = createComposeRule()
    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext
    private val zone = ZoneId.systemDefault()
    private val day = LocalDate.of(2026, 12, 7)

    private val meeting = run {
        val s = ZonedDateTime.of(LocalDateTime.of(2026, 12, 7, 10, 0), zone).toInstant()
        Event(id = 5, title = "Design review", location = "Room 2", time = EventTime.Timed(s, s.plusSeconds(3600), zone), reminders = listOf(15))
    }

    private fun monthState(zoomed: Boolean = false) = CalendarUiState(
        month = YearMonth.from(day),
        selected = day,
        today = day,
        firstDayOfWeek = DayOfWeek.MONDAY,
        zoomedOut = zoomed,
        weeks = buildMonth(YearMonth.from(day), DayOfWeek.MONDAY, listOf(meeting), zone),
        agenda = Recurrence.on(listOf(meeting), day, zone),
        loaded = true,
    )

    private class Recorder {
        val calls = ArrayList<String>()
        fun callbacks() = CalendarCallbacks(
            select = { calls += "select $it" },
            showMonth = { calls += "month $it" },
            zoomOut = { calls += "zoomOut" },
            showYear = { calls += "year $it" },
            goToday = { calls += "today" },
            openDay = { calls += "day $it" },
            newEvent = { calls += "new $it" },
            openEvent = { calls += "open $it" },
        )
    }

    @Test fun monthShowsAgendaAndRoutesTaps() {
        val r = Recorder()
        compose.setContent { AeroTheme(darkTheme = false) { CalendarContent(monthState(), r.callbacks()) } }
        compose.onNodeWithTag(CalendarTags.day(day)).assertIsSelected()
        compose.onNodeWithTag(CalendarTags.day(day.plusDays(1))).performClick()
        compose.onNodeWithText("Design review").performScrollTo().performClick()
        compose.onNodeWithTag(CalendarTags.NEW_EVENT).performClick()
        assertEquals(listOf("select ${day.plusDays(1)}", "open 5", "new $day"), r.calls)
    }

    @Test fun headerZoomsOutAndYearPicksMonth() {
        val r = Recorder()
        compose.setContent { AeroTheme(darkTheme = false) { CalendarContent(monthState(zoomed = true), r.callbacks()) } }
        compose.onNodeWithTag(CalendarTags.month(YearMonth.of(2026, 3))).performClick()
        assertEquals(listOf("month 2026-03"), r.calls)
    }

    @Test fun dayViewShowsBlocksAndCreatesAtHour() {
        val calls = ArrayList<String>()
        val occ = Recurrence.on(listOf(meeting), day, zone)
        val state = DayUiState(day, day, Instant.now(), blocks = TimelineLayout.layout(occ, day), loaded = true)
        compose.setContent {
            AeroTheme(darkTheme = false) {
                DayContent(state, DayCallbacks({ calls += "show $it" }, { d, h -> calls += "new $d $h" }, { calls += "open $it" }, {}))
            }
        }
        compose.onNodeWithTag(DayTags.block(5, 0)).performScrollTo().performClick()
        compose.onNodeWithTag(DayTags.hour(14)).performScrollTo().performClick()
        assertEquals(listOf("open 5", "new $day 14"), calls)
    }

    @Test fun editorRequiresTitleAndValidTimes() {
        var saved = false
        val draft = EventDraft(null, EventDraft.Defaults(day, 9, 15, zone, LocalDateTime.of(day, java.time.LocalTime.of(8, 0))))
        compose.setContent {
            AeroTheme(darkTheme = false) {
                EventEditorContent(draft, DayOfWeek.MONDAY, day, onSave = { saved = true }, onDelete = {}, onCancel = {})
            }
        }
        compose.onNodeWithTag(EditorTags.OK).assertIsNotEnabled()
        compose.onNodeWithTag(EditorTags.TITLE).performTextInput("Dentist")
        compose.onNodeWithTag(EditorTags.OK).assertIsEnabled()
        compose.onNodeWithText(ctx.resources.getQuantityString(R.plurals.reminder_minutes_before, 15, 15)).performScrollTo().assertExists()

        compose.runOnIdle { draft.endDate = day.minusDays(1) }
        compose.onNodeWithTag(EditorTags.END_ERROR).assertExists()
        compose.onNodeWithTag(EditorTags.OK).assertIsNotEnabled()

        compose.runOnIdle { draft.endDate = day }
        compose.onNodeWithTag(EditorTags.OK).performClick()
        assertTrue(saved)
        assertEquals("Dentist", draft.toEvent()!!.title)
    }
}

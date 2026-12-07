package com.planner

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.planner.domain.settings.AppSettings
import com.planner.domain.tasks.Quadrant
import com.planner.domain.tasks.Task
import com.planner.domain.tasks.arrangeByQuadrant
import com.planner.feature.calculator.CalcTags
import com.planner.feature.calculator.CalculatorContent
import com.planner.feature.calculator.engine.CalcState
import com.planner.feature.calendar.CalendarCallbacks
import com.planner.feature.calendar.CalendarContent
import com.planner.feature.calendar.CalendarTags
import com.planner.feature.calendar.CalendarUiState
import com.planner.feature.calendar.buildMonth
import com.planner.feature.settings.PermissionStatus
import com.planner.feature.settings.SettingsCallbacks
import com.planner.feature.settings.SettingsContent
import com.planner.feature.settings.SettingsSection
import com.planner.feature.settings.SettingsTags
import com.planner.feature.tasks.MatrixContent
import com.planner.feature.tasks.TasksCallbacks
import com.planner.feature.tasks.TasksUiState
import com.planner.ui.theme.AeroTheme
import com.planner.ui.theme.LocalCompactHeight
import org.junit.Rule
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/**
 * A 360dp square display: the space left for a screen beside the docked taskbar, under the status
 * bar. Key controls must be visible without scrolling.
 */
class SquareScreenTest {
    @get:Rule val compose = createComposeRule()

    private fun show(content: @Composable () -> Unit) = compose.setContent {
        CompositionLocalProvider(LocalCompactHeight provides true) {
            AeroTheme(darkTheme = false) {
                Box(Modifier.size(width = 304.dp, height = 312.dp)) { content() }
            }
        }
    }

    @Test fun calendarShowsWholeMonthAndToolbar() {
        val day = LocalDate.of(2026, 12, 7)
        val month = YearMonth.from(day)
        val state = CalendarUiState(
            month = month, selected = day, today = day,
            weeks = buildMonth(month, DayOfWeek.MONDAY, emptyList(), ZoneId.systemDefault()), loaded = true,
        )
        show { CalendarContent(state, CalendarCallbacks({}, {}, {}, {}, {}, {}, {}, {})) }
        compose.onNodeWithTag(CalendarTags.TODAY).assertIsDisplayed()
        compose.onNodeWithTag(CalendarTags.NEW_EVENT).assertIsDisplayed()
        compose.onNodeWithTag(CalendarTags.day(state.weeks.first().first().date)).assertIsDisplayed()
        compose.onNodeWithTag(CalendarTags.day(state.weeks.last().last().date)).assertIsDisplayed()
    }

    @Test fun matrixShowsAllQuadrantsAndNewButton() {
        val tasks = Quadrant.entries.mapIndexed { i, q -> Task(id = i + 1L, title = "Task $i", quadrant = q) }
        val state = TasksUiState(byQuadrant = arrangeByQuadrant(tasks, false), all = tasks, loaded = true)
        show { MatrixContent(state, TasksCallbacks({}, { _, _ -> }, { _, _ -> }, {}, {}, {}, {})) }
        compose.onNodeWithTag("new_task").assertIsDisplayed()
        tasks.forEach { compose.onNodeWithTag("task_${it.id}").assertIsDisplayed() }
    }

    @Test fun calculatorFitsEveryKeyWithoutScrolling() {
        show { CalculatorContent(CalcState(), onKey = {}) }
        listOf(CalcTags.RESULT, "key_mc", "key_sqrt", "key_7", "key_reciprocal", "key_0", "key_equals").forEach {
            compose.onNodeWithTag(it).assertIsDisplayed()
        }
    }

    @Test fun settingsKeepsSectionLinksOnOneLine() {
        show { SettingsContent(AppSettings(), PermissionStatus(), SettingsCallbacks()) }
        compose.onNodeWithTag(SettingsTags.link(SettingsSection.APPEARANCE)).assertIsDisplayed()
        compose.onNodeWithTag(SettingsTags.section(SettingsSection.APPEARANCE)).assertIsDisplayed()
    }
}

package com.planner

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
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
import org.junit.Rule
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/** Every main screen still lays out, with its key controls reachable, at 200% font size on a narrow phone. */
class LargeFontTest {
    @get:Rule val compose = createComposeRule()

    private fun show(content: @Composable () -> Unit) = compose.setContent {
        val d = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(d.density, fontScale = 2f)) {
            AeroTheme(darkTheme = false) {
                androidx.compose.foundation.layout.Box(Modifier.width(360.dp)) { content() }
            }
        }
    }

    @Test fun calendar() {
        val day = LocalDate.of(2026, 12, 7)
        val state = CalendarUiState(
            month = YearMonth.from(day), selected = day, today = day,
            weeks = buildMonth(YearMonth.from(day), DayOfWeek.MONDAY, emptyList(), ZoneId.systemDefault()), loaded = true,
        )
        show { CalendarContent(state, CalendarCallbacks({}, {}, {}, {}, {}, {}, {}, {})) }
        compose.onNodeWithTag(CalendarTags.day(day)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag(CalendarTags.NEW_EVENT).performScrollTo().assertIsDisplayed()
    }

    @Test fun tasks() {
        val tasks = listOf(Task(id = 1, title = "A rather long task title that has to wrap", quadrant = Quadrant.DO))
        val state = TasksUiState(byQuadrant = arrangeByQuadrant(tasks, true), all = tasks, loaded = true)
        show { MatrixContent(state, TasksCallbacks({}, { _, _ -> }, { _, _ -> }, {}, {}, {}, {})) }
        compose.onNodeWithTag("task_1").assertIsDisplayed()
        compose.onNodeWithTag("new_task").assertIsDisplayed()
    }

    @Test fun calculator() {
        show { CalculatorContent(CalcState(), onKey = {}) }
        compose.onNodeWithTag(CalcTags.RESULT).assertIsDisplayed()
        compose.onNodeWithTag("key_equals").assertIsDisplayed()
    }

    @Test fun settings() {
        show { SettingsContent(AppSettings(), PermissionStatus(), SettingsCallbacks()) }
        compose.onNodeWithTag(SettingsTags.link(SettingsSection.ABOUT)).assertIsDisplayed()
    }
}

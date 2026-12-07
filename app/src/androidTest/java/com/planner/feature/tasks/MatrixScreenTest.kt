package com.planner.feature.tasks

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.planner.R
import com.planner.domain.tasks.Quadrant
import com.planner.domain.tasks.Task
import com.planner.domain.tasks.arrangeByQuadrant
import com.planner.ui.theme.AeroTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MatrixScreenTest {
    @get:Rule val compose = createComposeRule()
    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    private val tasks = listOf(
        Task(id = 1, title = "File taxes", quadrant = Quadrant.DO),
        Task(id = 2, title = "Plan trip", quadrant = Quadrant.SCHEDULE),
        Task(id = 3, title = "Old chore", quadrant = Quadrant.DO, completed = true),
    )

    private fun state(show: Boolean) = TasksUiState(
        byQuadrant = arrangeByQuadrant(tasks, show),
        openCounts = Quadrant.entries.associateWith { q -> tasks.count { it.quadrant == q && !it.completed } },
        showCompleted = show,
        loaded = true,
    )

    @Test fun showsQuadrantsAndTasksAndRoutesActions() {
        var opened: Quadrant? = null
        var completed: Pair<Long, Boolean>? = null
        val callbacks = TasksCallbacks(
            save = {}, setCompleted = { t, c -> completed = t.id to c }, moveTo = { _, _ -> },
            delete = {}, undo = {}, dismissUndo = {}, setShowCompleted = {}, openQuadrant = { opened = it },
        )
        compose.setContent { AeroTheme(darkTheme = false) { MatrixContent(state(show = false), callbacks) } }

        Quadrant.entries.forEach { compose.onNodeWithTag("quadrant_${it.name}").assertExists() }
        compose.onNodeWithText("File taxes").assertExists()
        compose.onNodeWithText("Plan trip").assertExists()
        compose.onNodeWithText("Old chore").assertDoesNotExist()

        compose.onNodeWithText(ctx.getString(R.string.quadrant_schedule)).performClick()
        assertEquals(Quadrant.SCHEDULE, opened)
    }

    @Test fun newTaskOpensEditor() {
        val callbacks = TasksCallbacks(
            save = {}, setCompleted = { _, _ -> }, moveTo = { _, _ -> },
            delete = {}, undo = {}, dismissUndo = {}, setShowCompleted = {},
        )
        compose.setContent { AeroTheme(darkTheme = false) { MatrixContent(state(show = true), callbacks) } }
        compose.onNodeWithText("Old chore").assertExists()
        compose.onNodeWithTag("new_task").performClick()
        compose.onNodeWithText(ctx.getString(R.string.task_new)).assertExists()
    }
}

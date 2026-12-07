package com.planner.feature.tasks

import androidx.lifecycle.SavedStateHandle
import com.planner.data.repo.DeletedTask
import com.planner.data.repo.TaskRepository
import com.planner.data.settings.SettingsRepository
import com.planner.domain.settings.AppSettings
import com.planner.domain.settings.GlassTintPreset
import com.planner.domain.settings.ThemeMode
import com.planner.domain.tasks.Quadrant
import com.planner.domain.tasks.Task
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.DayOfWeek

private class FakeTaskRepository : TaskRepository {
    val tasks = MutableStateFlow<List<Task>>(emptyList())
    private var nextId = 1L
    override fun observeTasks(): Flow<List<Task>> = tasks
    override fun observeTask(id: Long): Flow<Task?> = tasks.map { l -> l.firstOrNull { it.id == id } }
    override suspend fun save(task: Task): Long {
        val id = if (task.id == 0L) nextId++ else task.id
        tasks.update { l -> l.filterNot { it.id == id } + task.copy(id = id) }
        return id
    }
    override suspend fun setCompleted(id: Long, completed: Boolean) =
        tasks.update { l -> l.map { if (it.id == id) it.copy(completed = completed) else it } }
    override suspend fun moveTo(id: Long, quadrant: Quadrant) =
        tasks.update { l -> l.map { if (it.id == id) it.copy(quadrant = quadrant) else it } }
    override suspend fun delete(id: Long): DeletedTask? {
        val t = tasks.value.firstOrNull { it.id == id } ?: return null
        tasks.update { l -> l.filterNot { it.id == id } }
        return DeletedTask(t, t.linkedEventId)
    }
    override suspend fun restore(deleted: DeletedTask) = tasks.update { it + deleted.task }
}

class FakeSettingsRepository : SettingsRepository {
    override val settings = MutableStateFlow(AppSettings())
    override suspend fun setThemeMode(mode: ThemeMode) = settings.update { it.copy(themeMode = mode) }
    override suspend fun setGlassTint(tint: GlassTintPreset) = settings.update { it.copy(glassTint = tint) }
    override suspend fun setDefaultReminderMinutes(minutes: Int) = settings.update { it.copy(defaultReminderMinutes = minutes) }
    override suspend fun setFirstDayOfWeek(day: DayOfWeek) = settings.update { it.copy(firstDayOfWeek = day) }
    override suspend fun setShowCompletedTasks(show: Boolean) = settings.update { it.copy(showCompletedTasks = show) }
    override suspend fun setShowDeviceCalendars(show: Boolean) = settings.update { it.copy(showDeviceCalendars = show) }
    override suspend fun setNotificationPromptShown(shown: Boolean) = settings.update { it.copy(notificationPromptShown = shown) }
}

@OptIn(ExperimentalCoroutinesApi::class)
class TasksViewModelTest {
    private val repo = FakeTaskRepository()
    private val settings = FakeSettingsRepository()

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    private fun vm(quadrant: String? = null) =
        TasksViewModel(repo, settings, SavedStateHandle(listOfNotNull(quadrant?.let { TasksViewModel.QUADRANT_ARG to it }).toMap()))

    @Test fun countsOpenTasksPerQuadrant() = runTest {
        val vm = vm()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
        repo.save(Task(title = "a", quadrant = Quadrant.DO))
        repo.save(Task(title = "b", quadrant = Quadrant.DO, completed = true))
        repo.save(Task(title = "c", quadrant = Quadrant.DELEGATE))
        val s = vm.state.value
        assertEquals(1, s.openCounts[Quadrant.DO])
        assertEquals(1, s.openCounts[Quadrant.DELEGATE])
        assertEquals(2, s.byQuadrant.getValue(Quadrant.DO).size)
    }

    @Test fun deleteThenUndoRestoresTheTask() = runTest {
        val vm = vm()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
        val id = repo.save(Task(title = "Pay rent", quadrant = Quadrant.DO))
        val task = vm.state.value.byQuadrant.getValue(Quadrant.DO).single()

        vm.delete(task); advanceUntilIdle()
        assertEquals(0, vm.state.value.openCounts[Quadrant.DO])
        assertEquals("Pay rent", vm.state.value.undo?.title)

        vm.undoDelete(); advanceUntilIdle()
        assertNull(vm.state.value.undo)
        assertEquals(id, vm.state.value.byQuadrant.getValue(Quadrant.DO).single().id)
    }

    @Test fun dismissOnlyClearsTheMatchingNotice() = runTest {
        val vm = vm()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
        repo.save(Task(title = "x", quadrant = Quadrant.DO))
        vm.delete(vm.state.value.byQuadrant.getValue(Quadrant.DO).single()); advanceUntilIdle()
        val key = vm.state.value.undo!!.key
        vm.dismissUndo(key + 1)
        assertNotNull(vm.state.value.undo)
        vm.dismissUndo(key)
        assertNull(vm.state.value.undo)
    }

    @Test fun moveToChangesQuadrant() = runTest {
        val vm = vm()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
        repo.save(Task(title = "x", quadrant = Quadrant.DO))
        vm.moveTo(vm.state.value.byQuadrant.getValue(Quadrant.DO).single(), Quadrant.ELIMINATE); advanceUntilIdle()
        assertEquals(1, vm.state.value.byQuadrant.getValue(Quadrant.ELIMINATE).size)
        assertEquals(0, vm.state.value.byQuadrant.getValue(Quadrant.DO).size)
    }

    @Test fun showCompletedTogglePersistsToSettings() = runTest {
        val vm = vm()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
        repo.save(Task(title = "done", quadrant = Quadrant.DO, completed = true))
        vm.setShowCompleted(false); advanceUntilIdle()
        assertFalse(settings.settings.value.showCompletedTasks)
        assertEquals(0, vm.state.value.byQuadrant.getValue(Quadrant.DO).size)
    }

    @Test fun readsQuadrantArgument() {
        assertEquals(Quadrant.SCHEDULE, vm("SCHEDULE").quadrant)
        assertNull(vm("bogus").quadrant)
        assertNull(vm().quadrant)
    }
}

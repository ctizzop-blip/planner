package com.planner.feature.tasks

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.planner.data.repo.DeletedTask
import com.planner.data.repo.TaskRepository
import com.planner.data.settings.SettingsRepository
import com.planner.domain.settings.AppSettings
import com.planner.domain.tasks.Quadrant
import com.planner.domain.tasks.Task
import com.planner.domain.tasks.arrangeByQuadrant
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import javax.inject.Inject

/** A pending "Task deleted · Undo" notice. [key] makes each notice unique (restarts its timer). */
data class UndoNotice(val key: Long, val title: String, internal val deleted: DeletedTask)

data class TasksUiState(
    val byQuadrant: Map<Quadrant, List<Task>> = Quadrant.entries.associateWith { emptyList() },
    /** Number of open (not completed) tasks per quadrant, shown in the title bars. */
    val openCounts: Map<Quadrant, Int> = Quadrant.entries.associateWith { 0 },
    val showCompleted: Boolean = true,
    val firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
    val undo: UndoNotice? = null,
    /** Every task, including completed ones hidden from the lists (for links and pickers). */
    val all: List<Task> = emptyList(),
    val loaded: Boolean = false,
)

@HiltViewModel
class TasksViewModel @Inject constructor(
    private val repository: TaskRepository,
    private val settings: SettingsRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    /** Set when this ViewModel backs the full list of a single quadrant. */
    val quadrant: Quadrant? = savedStateHandle.get<String>(QUADRANT_ARG)?.let { name ->
        Quadrant.entries.firstOrNull { it.name == name }
    }

    /** Task to open in the editor when arriving from an event's link (quadrant list only). */
    val initialEditId: Long? = savedStateHandle.get<Long>(EDIT_ARG)?.takeIf { it > 0 }

    private val undo = MutableStateFlow<UndoNotice?>(null)

    val state: StateFlow<TasksUiState> = combine(
        repository.observeTasks(),
        settings.settings,
        undo,
    ) { tasks: List<Task>, prefs: AppSettings, undoNotice: UndoNotice? ->
        TasksUiState(
            byQuadrant = arrangeByQuadrant(tasks, prefs.showCompletedTasks),
            openCounts = Quadrant.entries.associateWith { q -> tasks.count { it.quadrant == q && !it.completed } },
            showCompleted = prefs.showCompletedTasks,
            firstDayOfWeek = prefs.firstDayOfWeek,
            undo = undoNotice,
            all = tasks,
            loaded = true,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TasksUiState())

    fun save(task: Task) = viewModelScope.launch { repository.save(task) }

    fun setCompleted(task: Task, completed: Boolean) = viewModelScope.launch { repository.setCompleted(task.id, completed) }

    fun moveTo(task: Task, quadrant: Quadrant) = viewModelScope.launch { repository.moveTo(task.id, quadrant) }

    fun delete(task: Task) = viewModelScope.launch {
        val deleted = repository.delete(task.id) ?: return@launch
        undo.value = UndoNotice(System.nanoTime(), task.title, deleted)
    }

    fun undoDelete() = viewModelScope.launch {
        val notice = undo.value ?: return@launch
        undo.value = null
        repository.restore(notice.deleted)
    }

    fun dismissUndo(key: Long) = undo.update { if (it?.key == key) null else it }

    fun setShowCompleted(show: Boolean) = viewModelScope.launch { settings.setShowCompletedTasks(show) }

    companion object {
        const val QUADRANT_ARG = "quadrant"
        const val EDIT_ARG = "edit"
    }
}

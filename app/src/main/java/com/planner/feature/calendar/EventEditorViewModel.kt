package com.planner.feature.calendar

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.planner.data.repo.EventRepository
import com.planner.data.repo.TaskRepository
import com.planner.domain.tasks.Task
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import com.planner.data.settings.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

@HiltViewModel
class EventEditorViewModel @Inject constructor(
    private val repository: EventRepository,
    private val taskRepository: TaskRepository,
    settings: SettingsRepository,
    private val clock: Clock,
    saved: SavedStateHandle,
) : ViewModel() {
    val eventId: Long = saved.get<Long>(CalendarRoutes.EVENT_ARG) ?: 0L
    private val date: LocalDate = saved.get<String>(CalendarRoutes.DATE_ARG)
        ?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: LocalDate.now(clock)
    private val hour: Int? = saved.get<Int>(CalendarRoutes.HOUR_ARG)?.takeIf { it in 0..23 }
    private val fromTaskId: Long? = saved.get<Long>(CalendarRoutes.TASK_ARG)?.takeIf { it > 0 }

    /** All tasks: to show the linked one and to pick a task to link. */
    val tasks: StateFlow<List<Task>> = taskRepository.observeTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Null while loading. */
    var draft: EventDraft? by mutableStateOf(null)
        private set
    var firstDayOfWeek: DayOfWeek by mutableStateOf(DayOfWeek.MONDAY)
        private set
    /** Set once saved or deleted; the screen then closes. */
    var finished by mutableStateOf(false)
        private set
    /** The event no longer exists (deleted elsewhere). */
    var missing by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch {
            val prefs = settings.settings.first()
            firstDayOfWeek = prefs.firstDayOfWeek
            val existing = if (eventId != 0L) repository.get(eventId) else null
            if (eventId != 0L && existing == null) { missing = true; return@launch }
            val created = EventDraft(
                existing,
                EventDraft.Defaults(
                    date = date,
                    hour = hour,
                    reminderMinutes = prefs.defaultReminderMinutes.takeIf { it >= 0 },
                    zone = clock.zone,
                    now = LocalDateTime.now(clock),
                ),
            )
            if (existing == null && fromTaskId != null) {
                taskRepository.observeTask(fromTaskId).first()?.let(created::prefillFrom)
            }
            draft = created
        }
    }

    fun today(): LocalDate = LocalDate.now(clock)

    fun save() {
        val event = draft?.toEvent() ?: return
        viewModelScope.launch {
            repository.save(event)
            finished = true
        }
    }

    /** "Link task ▸ New task…": saves the task now and links it to this event when the event is saved. */
    fun createTaskAndLink(task: Task) {
        viewModelScope.launch {
            val id = taskRepository.save(task)
            draft?.linkedTaskId = id
        }
    }

    fun setTaskCompleted(task: Task, completed: Boolean) {
        viewModelScope.launch { taskRepository.setCompleted(task.id, completed) }
    }

    fun delete() {
        if (eventId == 0L) return
        viewModelScope.launch {
            repository.delete(eventId)
            finished = true
        }
    }
}

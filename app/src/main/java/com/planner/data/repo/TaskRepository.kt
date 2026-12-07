package com.planner.data.repo

import androidx.room.withTransaction
import com.planner.data.db.EventLinkDao
import com.planner.data.db.PlannerDatabase
import com.planner.data.db.TaskDao
import com.planner.data.db.TaskEntity
import com.planner.data.db.TaskWithLink
import com.planner.domain.tasks.Due
import com.planner.domain.tasks.Quadrant
import com.planner.domain.tasks.Task
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/** What was deleted, so it can be restored (including its calendar link) by Undo. */
data class DeletedTask(val task: Task, val linkedEventId: Long?)

interface TaskRepository {
    fun observeTasks(): Flow<List<Task>>
    fun observeTask(id: Long): Flow<Task?>
    /** Inserts (id == 0) or updates; returns the id. */
    suspend fun save(task: Task): Long
    suspend fun setCompleted(id: Long, completed: Boolean)
    suspend fun moveTo(id: Long, quadrant: Quadrant)
    /** Deletes the task. A linked event is unlinked (never deleted). */
    suspend fun delete(id: Long): DeletedTask?
    suspend fun restore(deleted: DeletedTask)
}

@Singleton
class RoomTaskRepository @Inject constructor(
    private val db: PlannerDatabase,
    private val clock: Clock,
) : TaskRepository {
    private val tasks: TaskDao get() = db.taskDao()
    private val links: EventLinkDao get() = db.eventLinkDao()

    override fun observeTasks(): Flow<List<Task>> = tasks.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observeTask(id: Long): Flow<Task?> = tasks.observe(id).map { it?.toDomain() }

    override suspend fun save(task: Task): Long = db.withTransaction {
        val now = clock.millis()
        if (task.id == 0L) {
            val order = tasks.maxSortOrder(task.quadrant.name) + 1
            tasks.insert(task.toEntity(createdAt = now, updatedAt = now, sortOrder = order))
        } else {
            val existing = tasks.get(task.id)
            val quadrantChanged = existing != null && existing.quadrant != task.quadrant.name
            val order = if (quadrantChanged) tasks.maxSortOrder(task.quadrant.name) + 1 else existing?.sortOrder ?: task.sortOrder
            tasks.update(task.toEntity(createdAt = existing?.createdAt ?: now, updatedAt = now, sortOrder = order))
            task.id
        }
    }

    override suspend fun setCompleted(id: Long, completed: Boolean) = tasks.setCompleted(id, completed, clock.millis())

    override suspend fun moveTo(id: Long, quadrant: Quadrant) = db.withTransaction {
        val current = tasks.get(id) ?: return@withTransaction
        if (current.quadrant == quadrant.name) return@withTransaction
        tasks.move(id, quadrant.name, tasks.maxSortOrder(quadrant.name) + 1, clock.millis())
    }

    override suspend fun delete(id: Long): DeletedTask? = db.withTransaction {
        val entity = tasks.get(id) ?: return@withTransaction null
        val eventId = links.eventIdForTask(id)
        tasks.delete(id) // FK ON DELETE SET NULL unlinks the event.
        DeletedTask(entity.toDomain(eventId), eventId)
    }

    override suspend fun restore(deleted: DeletedTask) {
        db.withTransaction {
            val t = deleted.task
            val id = tasks.insert(t.toEntity(createdAt = t.createdAt.toEpochMilli(), updatedAt = clock.millis(), sortOrder = t.sortOrder))
            deleted.linkedEventId?.let { links.linkIfFree(it, id) }
        }
    }
}

// ------------------------------------------------------------------ mapping

private fun TaskWithLink.toDomain(): Task = task.toDomain(linkedEventId)

private fun TaskEntity.toDomain(linkedEventId: Long?): Task = Task(
    id = id,
    title = title,
    notes = notes,
    quadrant = Quadrant.entries.firstOrNull { it.name == quadrant } ?: Quadrant.SCHEDULE,
    due = dueAt?.let { Due(Instant.ofEpochMilli(it), dueZone?.let(::zoneOrDefault) ?: ZoneId.systemDefault(), dueHasTime) },
    delegatedTo = delegatedTo,
    completed = completed,
    sortOrder = sortOrder,
    createdAt = Instant.ofEpochMilli(createdAt),
    updatedAt = Instant.ofEpochMilli(updatedAt),
    linkedEventId = linkedEventId,
)

private fun zoneOrDefault(id: String): ZoneId = runCatching { ZoneId.of(id) }.getOrDefault(ZoneId.systemDefault())

private fun Task.toEntity(createdAt: Long, updatedAt: Long, sortOrder: Int) = TaskEntity(
    id = id,
    title = title.trim(),
    notes = notes,
    quadrant = quadrant.name,
    dueAt = due?.at?.toEpochMilli(),
    dueZone = due?.zone?.id,
    dueHasTime = due?.hasTime ?: true,
    delegatedTo = delegatedTo?.trim()?.ifEmpty { null },
    completed = completed,
    sortOrder = sortOrder,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

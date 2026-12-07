package com.planner.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** A task row joined with the id of the event linked to it (if any). */
data class TaskWithLink(
    @androidx.room.Embedded val task: TaskEntity,
    val linkedEventId: Long?,
)

@Dao
interface TaskDao {
    @Query(
        """SELECT tasks.*, events.id AS linkedEventId FROM tasks
           LEFT JOIN events ON events.linkedTaskId = tasks.id""",
    )
    fun observeAll(): Flow<List<TaskWithLink>>

    @Query(
        """SELECT tasks.*, events.id AS linkedEventId FROM tasks
           LEFT JOIN events ON events.linkedTaskId = tasks.id WHERE tasks.id = :id""",
    )
    fun observe(id: Long): Flow<TaskWithLink?>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun get(id: Long): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(task: TaskEntity): Long

    @Update
    suspend fun update(task: TaskEntity)

    @Query("UPDATE tasks SET completed = :completed, updatedAt = :now WHERE id = :id")
    suspend fun setCompleted(id: Long, completed: Boolean, now: Long)

    @Query("UPDATE tasks SET quadrant = :quadrant, sortOrder = :sortOrder, updatedAt = :now WHERE id = :id")
    suspend fun move(id: Long, quadrant: String, sortOrder: Int, now: Long)

    @Query("SELECT COALESCE(MAX(sortOrder), 0) FROM tasks WHERE quadrant = :quadrant")
    suspend fun maxSortOrder(quadrant: String): Int

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface EventLinkDao {
    @Query("SELECT id FROM events WHERE linkedTaskId = :taskId")
    suspend fun eventIdForTask(taskId: Long): Long?

    @Query("SELECT linkedTaskId FROM events WHERE id = :eventId")
    suspend fun taskIdForEvent(eventId: Long): Long?

    /** Links only if the event still exists and is not linked to something else. */
    @Query("UPDATE events SET linkedTaskId = :taskId WHERE id = :eventId AND linkedTaskId IS NULL")
    suspend fun linkIfFree(eventId: Long, taskId: Long): Int

    /** Points [eventId] at [taskId] (or clears it with null). */
    @Query("UPDATE events SET linkedTaskId = :taskId, updatedAt = :now WHERE id = :eventId")
    suspend fun setLink(eventId: Long, taskId: Long?, now: Long): Int

    /** Frees [taskId] from whichever event other than [exceptEventId] links to it (links are one-to-one). */
    @Query("UPDATE events SET linkedTaskId = NULL, updatedAt = :now WHERE linkedTaskId = :taskId AND id != :exceptEventId")
    suspend fun releaseTask(taskId: Long, exceptEventId: Long, now: Long)

    @Insert
    suspend fun insertEvent(event: EventEntity): Long

    @Query("DELETE FROM events WHERE id = :id")
    suspend fun deleteEvent(id: Long)
}


package com.planner.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "tasks", indices = [Index("quadrant")])
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String,
    /** Quadrant enum name. */
    val quadrant: String,
    /** Due instant in epoch millis (UTC); for date-only tasks, the start of that day in [dueZone]. */
    val dueAt: Long?,
    val dueZone: String?,
    @ColumnInfo(defaultValue = "1") val dueHasTime: Boolean,
    val delegatedTo: String?,
    val completed: Boolean,
    val sortOrder: Int,
    val createdAt: Long,
    val updatedAt: Long,
)

/**
 * Calendar event. The task link lives here as a nullable FK with a UNIQUE index (one task ↔ one event)
 * and ON DELETE SET NULL, so deleting a task unlinks it and deleting an event never touches the task.
 */
@Entity(
    tableName = "events",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["linkedTaskId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index(value = ["linkedTaskId"], unique = true), Index("startAt"), Index("startDate")],
)
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val location: String,
    val notes: String,
    /** ARGB color. */
    val color: Int,
    val allDay: Boolean,
    /** Timed events: start/end instants in epoch millis (UTC). Null for all-day events. */
    val startAt: Long?,
    val endAt: Long?,
    /** Zone the event was created in; recurrence is expanded in this zone (keeps 9:00 at 9:00 across DST). */
    val zoneId: String,
    /** All-day events: LocalDate epoch days (floating, timezone-independent). Null for timed events. */
    val startDate: Long?,
    val endDate: Long?,
    /** Repeat rule enum name: NONE, DAILY, WEEKLY, MONTHLY, YEARLY. */
    val repeat: String,
    val linkedTaskId: Long?,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "reminders",
    foreignKeys = [
        ForeignKey(
            entity = EventEntity::class,
            parentColumns = ["id"],
            childColumns = ["eventId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("eventId")],
)
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventId: Long,
    /** Minutes before the occurrence start (0 = at time of event). */
    val minutesBefore: Int,
    /** If snoozed, the epoch millis the snoozed reminder fires at. */
    val snoozedUntil: Long?,
    /**
     * Watermark (epoch millis): only occurrences starting after this still need this reminder. Set to
     * the occurrence start when the reminder fires, and to the creation time for new reminders, so
     * nothing fires twice and editing an event never re-fires a reminder that already went off.
     */
    val lastFiredOccurrence: Long?,
)

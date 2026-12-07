package com.planner.domain.tasks

import java.time.Instant
import java.time.ZoneId

/** The four Eisenhower quadrants. Stored by name. */
enum class Quadrant(val urgent: Boolean, val important: Boolean) {
    DO(urgent = true, important = true),
    SCHEDULE(urgent = false, important = true),
    DELEGATE(urgent = true, important = false),
    ELIMINATE(urgent = false, important = false),
}

/** A due moment: an instant plus the zone it was entered in; [hasTime] false means "due that day". */
data class Due(val at: Instant, val zone: ZoneId, val hasTime: Boolean)

data class Task(
    val id: Long = 0,
    val title: String,
    val notes: String = "",
    val quadrant: Quadrant,
    val due: Due? = null,
    val delegatedTo: String? = null,
    val completed: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Instant = Instant.EPOCH,
    val updatedAt: Instant = Instant.EPOCH,
    /** Id of the calendar event linked to this task, if any (read from the events table). */
    val linkedEventId: Long? = null,
)

/**
 * Display order inside a quadrant: open tasks first, earliest due first (no due date last),
 * then manual order, then oldest first. Completed tasks sink to the bottom.
 */
val TaskDisplayOrder: Comparator<Task> =
    compareBy<Task> { it.completed }
        .thenBy(nullsLast()) { it.due?.at }
        .thenBy { it.sortOrder }
        .thenBy { it.createdAt }
        .thenBy { it.id }

/** Groups tasks by quadrant in display order, optionally hiding completed ones. */
fun arrangeByQuadrant(tasks: List<Task>, showCompleted: Boolean): Map<Quadrant, List<Task>> {
    val visible = if (showCompleted) tasks else tasks.filterNot { it.completed }
    val grouped = visible.groupBy { it.quadrant }
    return Quadrant.entries.associateWith { q -> grouped[q].orEmpty().sortedWith(TaskDisplayOrder) }
}

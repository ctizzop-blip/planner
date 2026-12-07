package com.planner.data.repo

import androidx.room.withTransaction
import com.planner.data.db.PlannerDatabase
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The task ↔ event link (a nullable, unique `events.linkedTaskId`). Linking replaces any previous
 * partner on either side; unlinking never deletes anything.
 */
interface LinkRepository {
    suspend fun link(taskId: Long, eventId: Long)
    suspend fun unlinkEvent(eventId: Long)
    suspend fun unlinkTask(taskId: Long)
}

@Singleton
class RoomLinkRepository @Inject constructor(
    private val db: PlannerDatabase,
    private val clock: Clock,
) : LinkRepository {
    private val links get() = db.eventLinkDao()

    override suspend fun link(taskId: Long, eventId: Long) {
        db.withTransaction {
            val now = clock.millis()
            links.releaseTask(taskId, exceptEventId = eventId, now = now)
            links.setLink(eventId, taskId, now)
        }
    }

    override suspend fun unlinkEvent(eventId: Long) {
        links.setLink(eventId, null, clock.millis())
    }

    override suspend fun unlinkTask(taskId: Long) {
        links.releaseTask(taskId, exceptEventId = -1, now = clock.millis())
    }
}

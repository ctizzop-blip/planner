package com.planner.data.repo

import androidx.room.withTransaction
import com.planner.data.db.PlannerDatabase
import com.planner.data.db.ReminderEntity
import com.planner.domain.calendar.Event
import com.planner.reminders.ReminderSync
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

interface EventRepository {
    fun observeEvents(): Flow<List<Event>>
    fun observeEvent(id: Long): Flow<Event?>
    suspend fun get(id: Long): Event?
    /** Inserts or updates, then reschedules the event's reminders. Returns the event id. */
    suspend fun save(event: Event): Long
    /** Deletes the event (its reminders cascade; a linked task is only unlinked). */
    suspend fun delete(id: Long)
}

@Singleton
class RoomEventRepository @Inject constructor(
    private val db: PlannerDatabase,
    private val clock: Clock,
    private val reminders: ReminderSync,
) : EventRepository {
    private val events get() = db.eventDao()
    private val reminderDao get() = db.reminderDao()

    override fun observeEvents(): Flow<List<Event>> = events.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observeEvent(id: Long): Flow<Event?> = events.observe(id).map { it?.toDomain() }

    override suspend fun get(id: Long): Event? = events.get(id)?.toDomain()

    override suspend fun save(event: Event): Long {
        val now = clock.millis()
        val removed = ArrayList<Long>()
        val id = db.withTransaction {
            val existing = if (event.id == 0L) null else events.get(event.id)
            // A task links to at most one event: take it over from any other event first.
            event.linkedTaskId?.let { db.eventLinkDao().releaseTask(it, exceptEventId = event.id, now = now) }
            val id = if (existing == null) {
                events.insert(event.copy(id = 0).toEntity(createdAt = now, updatedAt = now))
            } else {
                val entity = event.toEntity(createdAt = existing.event.createdAt, updatedAt = now)
                events.update(entity)
                // Keep reminders (and what they already fired) when only non-time fields changed.
                val keep = if (existing.event.scheduleDiffers(entity)) emptyList() else existing.reminders
                val wanted = event.reminders.toMutableList()
                val kept = keep.filter { r -> wanted.remove(r.minutesBefore) }
                removed += existing.reminders.map { it.id } - kept.map { it.id }.toSet()
                if (removed.isNotEmpty()) reminderDao.delete(removed)
                insertReminders(event.id, wanted, now)
                return@withTransaction event.id
            }
            insertReminders(id, event.reminders, now)
            id
        }
        reminders.cancel(removed)
        reminders.rescheduleEvent(id)
        return id
    }

    private suspend fun insertReminders(eventId: Long, minutes: List<Int>, now: Long) {
        if (minutes.isEmpty()) return
        reminderDao.insertAll(minutes.distinct().map { ReminderEntity(eventId = eventId, minutesBefore = it, snoozedUntil = null, lastFiredOccurrence = now) })
    }

    override suspend fun delete(id: Long) {
        val ids = reminderDao.forEvent(id).map { it.id }
        events.delete(id)
        reminders.cancel(ids)
    }
}

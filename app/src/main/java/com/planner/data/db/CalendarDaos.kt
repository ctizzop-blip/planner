package com.planner.data.db

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class EventWithReminders(
    @Embedded val event: EventEntity,
    @Relation(parentColumn = "id", entityColumn = "eventId") val reminders: List<ReminderEntity>,
)

@Dao
interface EventDao {
    /** All events; recurrences are expanded in memory, so the whole (personal-sized) table is loaded. */
    @Transaction
    @Query("SELECT * FROM events ORDER BY id")
    fun observeAll(): Flow<List<EventWithReminders>>

    @Transaction
    @Query("SELECT * FROM events WHERE id = :id")
    fun observe(id: Long): Flow<EventWithReminders?>

    @Transaction
    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun get(id: Long): EventWithReminders?

    @Transaction
    @Query("SELECT * FROM events WHERE id IN (SELECT DISTINCT eventId FROM reminders)")
    suspend fun allWithReminders(): List<EventWithReminders>

    @Insert
    suspend fun insert(event: EventEntity): Long

    @Update
    suspend fun update(event: EventEntity)

    @Query("DELETE FROM events WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface ReminderDao {
    @Insert
    suspend fun insertAll(reminders: List<ReminderEntity>): List<Long>

    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun get(id: Long): ReminderEntity?

    @Query("SELECT * FROM reminders WHERE eventId = :eventId ORDER BY minutesBefore")
    suspend fun forEvent(eventId: Long): List<ReminderEntity>

    @Query("DELETE FROM reminders WHERE id IN (:ids)")
    suspend fun delete(ids: List<Long>)

    @Query("UPDATE reminders SET lastFiredOccurrence = :occurrence, snoozedUntil = NULL WHERE id = :id")
    suspend fun markFired(id: Long, occurrence: Long)

    @Query("UPDATE reminders SET snoozedUntil = :until WHERE id = :id")
    suspend fun snooze(id: Long, until: Long)
}

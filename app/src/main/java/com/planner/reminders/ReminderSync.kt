package com.planner.reminders

import com.planner.data.db.PlannerDatabase
import com.planner.data.repo.toDomain
import com.planner.data.repo.toState
import com.planner.domain.calendar.Event
import com.planner.domain.calendar.Recurrence
import com.planner.domain.calendar.ReminderTimes
import com.planner.domain.calendar.ReminderTrigger
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.time.Clock
import java.time.Instant
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

/** What a fired reminder shows: in the system notification and in the in-app balloon. */
data class ReminderAlert(
    val reminderId: Long,
    val event: Event,
    val start: ZonedDateTime,
    val end: ZonedDateTime,
)

/** Wakes alarms for the device: implemented with AlarmManager, faked in tests. */
interface ReminderScheduler {
    fun schedule(trigger: ReminderTrigger, eventId: Long)
    fun cancel(reminderId: Long)
}

/** Fired reminders, for the in-app balloon. Emissions with nobody listening (app closed) are dropped. */
@Singleton
class InAppReminderBus @Inject constructor() {
    private val flow = MutableSharedFlow<ReminderAlert>(extraBufferCapacity = 8)
    val alerts: SharedFlow<ReminderAlert> = flow.asSharedFlow()
    fun post(alert: ReminderAlert) { flow.tryEmit(alert) }
}

/**
 * Keeps one pending alarm per reminder in step with the database. Each alarm is for the next
 * occurrence only; when it fires, the following occurrence is scheduled.
 */
@Singleton
class ReminderSync @Inject constructor(
    private val db: PlannerDatabase,
    private val scheduler: ReminderScheduler,
    private val clock: Clock,
) {
    private val events get() = db.eventDao()
    private val reminders get() = db.reminderDao()

    /** After boot, a time or time-zone change, an app update, or a permission change. */
    suspend fun rescheduleAll() {
        events.allWithReminders().forEach { scheduleRows(it.toDomain(), it.reminders.map { r -> r.toState() }) }
    }

    suspend fun rescheduleEvent(eventId: Long) {
        val row = events.get(eventId) ?: return
        scheduleRows(row.toDomain(), row.reminders.map { it.toState() })
    }

    fun cancel(reminderIds: Collection<Long>) = reminderIds.forEach(scheduler::cancel)

    private fun scheduleRows(event: Event, states: List<com.planner.domain.calendar.ReminderState>) {
        val now = clock.instant()
        states.forEach { state ->
            val trigger = ReminderTimes.next(event, state, now, clock.zone)
            if (trigger == null) scheduler.cancel(state.id) else scheduler.schedule(trigger, event.id)
        }
    }

    /**
     * Called when an alarm goes off. Returns what to show, or null when the alarm is stale (the
     * event was edited or deleted since it was set); either way the next alarm is scheduled.
     */
    suspend fun onAlarm(reminderId: Long, occurrenceKey: Long): ReminderAlert? {
        val reminder = reminders.get(reminderId) ?: return null
        val row = events.get(reminder.eventId) ?: return null
        val event = row.toDomain()
        val now = clock.instant()
        val expected = ReminderTimes.next(event, reminder.toState(), now, clock.zone)
        // Alarms can be late but are never early by more than the clock skew allowance.
        val due = expected != null && expected.occurrenceKey == occurrenceKey &&
            !expected.at.isAfter(now.plusSeconds(EARLY_ALLOWANCE_SECONDS))
        if (!due) {
            if (expected == null) scheduler.cancel(reminderId) else scheduler.schedule(expected, event.id)
            return null
        }
        reminders.markFired(reminderId, occurrenceKey)
        rescheduleEvent(event.id)
        val occurrence = Recurrence.firstStartingAfter(event, Instant.ofEpochMilli(occurrenceKey).minusMillis(1), clock.zone)
            ?: return null
        return ReminderAlert(reminderId, event, occurrence.start, occurrence.end)
    }

    /** "Snooze 10 min": fires the same occurrence again later. */
    suspend fun snooze(reminderId: Long) {
        val reminder = reminders.get(reminderId) ?: return
        reminders.snooze(reminderId, clock.instant().plus(ReminderTimes.SNOOZE).toEpochMilli())
        rescheduleEvent(reminder.eventId)
    }

    private companion object {
        const val EARLY_ALLOWANCE_SECONDS = 60L
    }
}

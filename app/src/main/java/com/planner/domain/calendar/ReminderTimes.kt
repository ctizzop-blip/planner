package com.planner.domain.calendar

import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/** Persistent state of one reminder, mirrored from the database. */
data class ReminderState(
    val id: Long,
    val eventId: Long,
    val minutesBefore: Int,
    /** When set and in the future, the reminder was snoozed and fires again at this instant. */
    val snoozedUntil: Instant? = null,
    /**
     * Watermark: only occurrences starting strictly after this instant still need this reminder.
     * Set to the occurrence's start when it fires, and to "now" when the reminder is created.
     */
    val watermark: Instant? = null,
)

/** When to wake up, and for which occurrence. */
data class ReminderTrigger(
    val reminderId: Long,
    val at: Instant,
    /** Start of the occurrence this trigger is for (epoch millis; [Occurrence.key]). */
    val occurrenceKey: Long,
    val snoozed: Boolean,
)

/** Pure reminder-time calculations. */
object ReminderTimes {
    /**
     * A reminder whose time has passed (phone off, alarm delayed) still fires as long as its event
     * started no more than this long ago.
     */
    val LATE_GRACE: Duration = Duration.ofMinutes(5)

    /** Snooze length for the notification action. */
    val SNOOZE: Duration = Duration.ofMinutes(10)

    /** Common reminder offsets offered in the editor, in minutes. */
    val PRESETS: List<Int> = listOf(0, 5, 15, 30, 60, 1440)

    /**
     * The next time [reminder] should fire, or null when nothing is left to remind about. A trigger
     * already in the past is moved to [now], so missed reminders fire right away.
     */
    fun next(event: Event, reminder: ReminderState, now: Instant, zone: ZoneId): ReminderTrigger? {
        val snooze = reminder.snoozedUntil
        if (snooze != null && reminder.watermark != null && snooze.isAfter(now.minus(LATE_GRACE))) {
            return ReminderTrigger(reminder.id, maxOf(snooze, now), reminder.watermark.toEpochMilli(), snoozed = true)
        }
        // Occurrences that started more than LATE_GRACE ago are too late to remind about.
        val floor = now.minus(LATE_GRACE).minusNanos(1)
        val after = reminder.watermark?.let { maxOf(it, floor) } ?: floor
        val occurrence = Recurrence.firstStartingAfter(event, after, zone) ?: return null
        val start = occurrence.start.toInstant()
        val at = start.minus(Duration.ofMinutes(reminder.minutesBefore.toLong()))
        return ReminderTrigger(reminder.id, maxOf(at, now), occurrence.key, snoozed = false)
    }
}

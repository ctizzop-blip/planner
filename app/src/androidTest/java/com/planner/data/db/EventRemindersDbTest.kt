package com.planner.data.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.planner.data.repo.RoomEventRepository
import com.planner.data.repo.RoomTaskRepository
import com.planner.domain.calendar.Event
import com.planner.domain.calendar.EventTime
import com.planner.domain.calendar.ReminderTrigger
import com.planner.domain.calendar.Repeat
import com.planner.domain.tasks.Quadrant
import com.planner.domain.tasks.Task
import com.planner.reminders.ReminderScheduler
import com.planner.reminders.ReminderSync
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

private class FakeScheduler : ReminderScheduler {
    val pending = HashMap<Long, ReminderTrigger>()
    val cancelled = ArrayList<Long>()
    override fun schedule(trigger: ReminderTrigger, eventId: Long) { pending[trigger.reminderId] = trigger }
    override fun cancel(reminderId: Long) { pending.remove(reminderId); cancelled += reminderId }
}

/** A clock the test can move. */
private class TestClock(var now: Instant, private val zone: ZoneId = ZoneOffset.UTC) : Clock() {
    override fun getZone(): ZoneId = zone
    override fun withZone(zone: ZoneId): Clock = TestClock(now, zone)
    override fun instant(): Instant = now
}

@RunWith(AndroidJUnit4::class)
class EventRemindersDbTest {
    private lateinit var db: PlannerDatabase
    private val scheduler = FakeScheduler()
    private val clock = TestClock(Instant.parse("2026-05-04T08:00:00Z"))
    private lateinit var sync: ReminderSync
    private lateinit var repo: RoomEventRepository

    private val start = Instant.parse("2026-05-04T10:00:00Z")

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), PlannerDatabase::class.java).build()
        sync = ReminderSync(db, scheduler, clock)
        repo = RoomEventRepository(db, clock, sync)
    }

    @After fun tearDown() = db.close()

    private fun event(reminders: List<Int>, repeat: Repeat = Repeat.NONE) = Event(
        title = "Standup",
        time = EventTime.Timed(start, start.plusSeconds(900), ZoneOffset.UTC),
        repeat = repeat,
        reminders = reminders,
    )

    @Test fun savingSchedulesEachReminder() = runTest {
        val id = repo.save(event(listOf(15, 60)))
        val triggers = scheduler.pending.values.sortedBy { it.at }
        assertEquals(listOf(Instant.parse("2026-05-04T09:00:00Z"), Instant.parse("2026-05-04T09:45:00Z")), triggers.map { it.at })
        assertEquals(listOf(15, 60), repo.get(id)!!.reminders)
    }

    @Test fun editingTitleKeepsRemindersButMovingTimeReplacesThem() = runTest {
        val id = repo.save(event(listOf(15)))
        val firstId = db.reminderDao().forEvent(id).single().id
        repo.save(repo.get(id)!!.copy(title = "Daily standup"))
        assertEquals(firstId, db.reminderDao().forEvent(id).single().id)

        val later = start.plusSeconds(3600)
        repo.save(repo.get(id)!!.copy(time = EventTime.Timed(later, later.plusSeconds(900), ZoneOffset.UTC)))
        val newId = db.reminderDao().forEvent(id).single().id
        assertTrue(newId != firstId)
        assertTrue(firstId in scheduler.cancelled)
        assertEquals(Instant.parse("2026-05-04T10:45:00Z"), scheduler.pending.getValue(newId).at)
    }

    @Test fun deletingEventCancelsAlarmsAndKeepsLinkedTask() = runTest {
        val taskId = RoomTaskRepository(db, clock).save(Task(title = "Prep", quadrant = Quadrant.DO))
        val id = repo.save(event(listOf(5)).copy(linkedTaskId = taskId))
        val reminderId = db.reminderDao().forEvent(id).single().id
        repo.delete(id)
        assertNull(repo.get(id))
        assertTrue(reminderId in scheduler.cancelled)
        assertNotNull(db.taskDao().get(taskId))
    }

    @Test fun alarmFiresOnceThenSchedulesNextOccurrence() = runTest {
        val id = repo.save(event(listOf(15), Repeat.DAILY))
        val reminderId = db.reminderDao().forEvent(id).single().id
        val trigger = scheduler.pending.getValue(reminderId)

        clock.now = trigger.at
        val alert = sync.onAlarm(reminderId, trigger.occurrenceKey)
        assertNotNull(alert)
        assertEquals(start, alert!!.start.toInstant())
        assertEquals(Instant.parse("2026-05-05T09:45:00Z"), scheduler.pending.getValue(reminderId).at)

        // A duplicate delivery of the same alarm shows nothing.
        assertNull(sync.onAlarm(reminderId, trigger.occurrenceKey))
    }

    @Test fun staleAlarmAfterEditShowsNothing() = runTest {
        val id = repo.save(event(listOf(15)))
        val reminderId = db.reminderDao().forEvent(id).single().id
        val old = scheduler.pending.getValue(reminderId)
        repo.save(repo.get(id)!!.copy(reminders = listOf(15, 30)))
        clock.now = old.at
        assertNotNull(sync.onAlarm(reminderId, old.occurrenceKey))
        assertNull(sync.onAlarm(reminderId, old.occurrenceKey - 1))
    }

    @Test fun snoozeReschedulesTenMinutesLater() = runTest {
        val id = repo.save(event(listOf(15)))
        val reminderId = db.reminderDao().forEvent(id).single().id
        val trigger = scheduler.pending.getValue(reminderId)
        clock.now = trigger.at
        sync.onAlarm(reminderId, trigger.occurrenceKey)
        sync.snooze(reminderId)
        val snoozed = scheduler.pending.getValue(reminderId)
        assertTrue(snoozed.snoozed)
        assertEquals(trigger.at.plusSeconds(600), snoozed.at)
        clock.now = snoozed.at
        assertNotNull(sync.onAlarm(reminderId, snoozed.occurrenceKey))
    }

    @Test fun rescheduleAllRestoresAlarmsAfterReboot() = runTest {
        repo.save(event(listOf(15)))
        repo.save(event(listOf(30)).copy(title = "Lunch"))
        scheduler.pending.clear()
        sync.rescheduleAll()
        assertEquals(2, scheduler.pending.size)
    }
}

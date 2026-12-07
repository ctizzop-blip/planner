package com.planner.data.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.planner.data.repo.RoomEventRepository
import com.planner.data.repo.RoomLinkRepository
import com.planner.data.repo.RoomTaskRepository
import com.planner.domain.calendar.Event
import com.planner.domain.calendar.EventTime
import com.planner.domain.calendar.ReminderTrigger
import com.planner.domain.tasks.Quadrant
import com.planner.domain.tasks.Task
import com.planner.reminders.ReminderScheduler
import com.planner.reminders.ReminderSync
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class LinkRepositoryDbTest {
    private lateinit var db: PlannerDatabase
    private lateinit var tasks: RoomTaskRepository
    private lateinit var events: RoomEventRepository
    private lateinit var links: RoomLinkRepository
    private val clock = Clock.fixed(Instant.parse("2026-06-01T08:00:00Z"), ZoneOffset.UTC)

    private object NoAlarms : ReminderScheduler {
        override fun schedule(trigger: ReminderTrigger, eventId: Long) = Unit
        override fun cancel(reminderId: Long) = Unit
    }

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), PlannerDatabase::class.java).build()
        tasks = RoomTaskRepository(db, clock)
        events = RoomEventRepository(db, clock, ReminderSync(db, NoAlarms, clock))
        links = RoomLinkRepository(db, clock)
    }

    @After fun tearDown() = db.close()

    private suspend fun newEvent(title: String, linkedTaskId: Long? = null): Long {
        val s = Instant.parse("2026-06-02T09:00:00Z")
        return events.save(Event(title = title, time = EventTime.Timed(s, s.plusSeconds(3600), ZoneOffset.UTC), linkedTaskId = linkedTaskId))
    }

    private suspend fun linkedEventOf(taskId: Long) = tasks.observeTask(taskId).first()?.linkedEventId

    @Test fun linkingIsOneToOneOnBothSides() = runTest {
        val t1 = tasks.save(Task(title = "t1", quadrant = Quadrant.DO))
        val t2 = tasks.save(Task(title = "t2", quadrant = Quadrant.DO))
        val e1 = newEvent("e1")
        val e2 = newEvent("e2")

        links.link(t1, e1)
        assertEquals(e1, linkedEventOf(t1))

        // Same task to another event: the first event lets go.
        links.link(t1, e2)
        assertEquals(e2, linkedEventOf(t1))
        assertNull(events.get(e1)!!.linkedTaskId)

        // Another task to that event: the event switches task.
        links.link(t2, e2)
        assertEquals(t2, events.get(e2)!!.linkedTaskId)
        assertNull(linkedEventOf(t1))
    }

    @Test fun savingAnEventForAnAlreadyLinkedTaskTakesTheLinkOver() = runTest {
        val t = tasks.save(Task(title = "Report", quadrant = Quadrant.SCHEDULE))
        val first = newEvent("first", linkedTaskId = t)
        val second = newEvent("second", linkedTaskId = t)
        assertNull(events.get(first)!!.linkedTaskId)
        assertEquals(t, events.get(second)!!.linkedTaskId)
        assertEquals(second, linkedEventOf(t))
    }

    @Test fun unlinkKeepsBothItems() = runTest {
        val t = tasks.save(Task(title = "Call", quadrant = Quadrant.DELEGATE))
        val e = newEvent("Call slot", linkedTaskId = t)
        links.unlinkTask(t)
        assertNull(linkedEventOf(t))
        assertNotNull(events.get(e))
        links.link(t, e)
        links.unlinkEvent(e)
        assertNull(events.get(e)!!.linkedTaskId)
        assertNotNull(tasks.observeTask(t).first())
    }

    @Test fun deletingEitherSideNeverDeletesTheOther() = runTest {
        val t = tasks.save(Task(title = "Prep", quadrant = Quadrant.DO))
        val e = newEvent("Meeting", linkedTaskId = t)
        tasks.delete(t)
        assertNotNull(events.get(e))
        assertNull(events.get(e)!!.linkedTaskId)

        val t2 = tasks.save(Task(title = "Prep 2", quadrant = Quadrant.DO))
        links.link(t2, e)
        events.delete(e)
        val task = tasks.observeTask(t2).first()
        assertNotNull(task)
        assertNull(task!!.linkedEventId)
    }
}

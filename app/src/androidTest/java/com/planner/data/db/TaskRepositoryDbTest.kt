package com.planner.data.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.planner.data.repo.RoomTaskRepository
import com.planner.domain.tasks.Quadrant
import com.planner.domain.tasks.Task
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
class TaskRepositoryDbTest {
    private lateinit var db: PlannerDatabase
    private lateinit var repo: RoomTaskRepository

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), PlannerDatabase::class.java).build()
        repo = RoomTaskRepository(db, Clock.fixed(Instant.parse("2026-03-01T10:00:00Z"), ZoneOffset.UTC))
    }

    @After fun tearDown() = db.close()

    private fun event(linkedTaskId: Long?) = EventEntity(
        title = "Meeting", location = "", notes = "", color = 0, allDay = false,
        startAt = 0, endAt = 3_600_000, zoneId = "UTC", startDate = null, endDate = null,
        repeat = "NONE", linkedTaskId = linkedTaskId, createdAt = 0, updatedAt = 0,
    )

    @Test fun deletingTaskUnlinksEventAndRestoreRelinks() = runTest {
        val taskId = repo.save(Task(title = "Prepare slides", quadrant = Quadrant.DO))
        val eventId = db.eventLinkDao().insertEvent(event(taskId))
        assertEquals(eventId, repo.observeTask(taskId).first()?.linkedEventId)

        val deleted = repo.delete(taskId)
        assertNotNull(deleted)
        assertEquals(eventId, deleted!!.linkedEventId)
        assertNull(db.eventLinkDao().taskIdForEvent(eventId))

        repo.restore(deleted)
        assertEquals(taskId, db.eventLinkDao().taskIdForEvent(eventId))
        assertEquals("Prepare slides", repo.observeTask(taskId).first()?.title)
    }

    @Test fun deletingEventKeepsTask() = runTest {
        val taskId = repo.save(Task(title = "Call bank", quadrant = Quadrant.SCHEDULE))
        val eventId = db.eventLinkDao().insertEvent(event(taskId))
        db.eventLinkDao().deleteEvent(eventId)
        val task = repo.observeTask(taskId).first()
        assertNotNull(task)
        assertNull(task!!.linkedEventId)
    }

    @Test fun moveAppendsToEndOfTargetQuadrant() = runTest {
        repo.save(Task(title = "a", quadrant = Quadrant.ELIMINATE))
        val id = repo.save(Task(title = "b", quadrant = Quadrant.DO))
        repo.moveTo(id, Quadrant.ELIMINATE)
        val moved = repo.observeTasks().first().single { it.id == id }
        assertEquals(Quadrant.ELIMINATE, moved.quadrant)
        assertEquals(2, moved.sortOrder)
    }
}

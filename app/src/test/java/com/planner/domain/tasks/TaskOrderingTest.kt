package com.planner.domain.tasks

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

class TaskOrderingTest {
    private fun task(id: Long, q: Quadrant = Quadrant.DO, due: Long? = null, done: Boolean = false, order: Int = 0) =
        Task(
            id = id, title = "t$id", quadrant = q, completed = done, sortOrder = order,
            due = due?.let { Due(Instant.ofEpochSecond(it), ZoneOffset.UTC, true) },
        )

    @Test fun everyQuadrantIsPresentEvenWhenEmpty() {
        val map = arrangeByQuadrant(emptyList(), showCompleted = true)
        assertEquals(Quadrant.entries.toSet(), map.keys)
        assertTrue(map.values.all { it.isEmpty() })
    }

    @Test fun openFirstThenDueAscendingNullsLastThenManualOrder() {
        val tasks = listOf(
            task(1, done = true, due = 1),
            task(2, order = 2),
            task(3, due = 500),
            task(4, due = 100),
            task(5, order = 1),
        )
        val ids = arrangeByQuadrant(tasks, showCompleted = true).getValue(Quadrant.DO).map { it.id }
        assertEquals(listOf(4L, 3L, 5L, 2L, 1L), ids)
    }

    @Test fun hidesCompletedWhenAsked() {
        val tasks = listOf(task(1, done = true), task(2))
        assertEquals(listOf(2L), arrangeByQuadrant(tasks, showCompleted = false).getValue(Quadrant.DO).map { it.id })
    }

    @Test fun groupsByQuadrant() {
        val map = arrangeByQuadrant(listOf(task(1, Quadrant.SCHEDULE), task(2, Quadrant.ELIMINATE)), true)
        assertEquals(listOf(1L), map.getValue(Quadrant.SCHEDULE).map { it.id })
        assertEquals(listOf(2L), map.getValue(Quadrant.ELIMINATE).map { it.id })
        assertTrue(map.getValue(Quadrant.DO).isEmpty())
    }
}

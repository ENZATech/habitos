package com.enzatech.habitos.domain

import com.enzatech.habitos.data.db.TaskEntity
import com.enzatech.habitos.data.db.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecoveryUseCasesTest {
    @Test fun rolloverMovesPastPlannedTasksAndIncrementsCount() {
        val moved = rolloverTasks(listOf(TaskEntity(id = 1, title = "Past", status = TaskStatus.PLANNED, scheduledEpochDay = 5, startMinute = 600, rolledOverCount = 2)), 8).single()
        assertEquals(8L, moved.scheduledEpochDay)
        assertNull(moved.startMinute)
        assertEquals(3, moved.rolledOverCount)
    }

    @Test fun rolloverLeavesDoneTasksUntouched() {
        val done = TaskEntity(id = 1, title = "Done", status = TaskStatus.DONE, scheduledEpochDay = 5, startMinute = 600)
        assertEquals(done, rolloverTasks(listOf(done), 8).single())
    }

    @Test fun badDayPrefersBigThreeAndCapsAtThree() {
        val tasks = (1..5).map { TaskEntity(id = it.toLong(), title = "Task $it", status = TaskStatus.PLANNED, isBig3 = it < 5, startMinute = it * 60) }
        assertEquals(listOf(1L, 2L, 3L), selectBadDayTasks(tasks).map { it.id })
    }

    @Test fun badDayFallsBackToEarliestThree() {
        val tasks = listOf(3, 1, 2, 4).map { TaskEntity(id = it.toLong(), title = "Task $it", status = TaskStatus.PLANNED, startMinute = it * 60) }
        assertEquals(listOf(1L, 2L, 3L), selectBadDayTasks(tasks).map { it.id })
    }
}

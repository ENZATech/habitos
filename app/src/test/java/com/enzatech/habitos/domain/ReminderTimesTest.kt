package com.enzatech.habitos.domain

import com.enzatech.habitos.data.db.TaskEntity
import com.enzatech.habitos.data.db.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class ReminderTimesTest {
    private val zone = ZoneId.of("UTC")
    private val day = LocalDate.of(2030, 1, 2).toEpochDay()
    private val start = LocalDate.of(2030, 1, 2).atTime(10, 0).atZone(zone).toInstant().toEpochMilli()

    @Test fun normalCaseProducesFourReminderKinds() {
        val times = computeReminderTimes(TaskEntity(title = "Study", status = TaskStatus.PLANNED, scheduledEpochDay = day, startMinute = 600), 10, start - 60 * 60_000L, zone)
        assertEquals(listOf(ReminderKind.LEAD, ReminderKind.START, ReminderKind.NUDGE, ReminderKind.WRAP_UP), times.map { it.kind })
    }

    @Test fun noStartTimeProducesNoReminders() {
        assertTrue(computeReminderTimes(TaskEntity(title = "Study", status = TaskStatus.PLANNED, scheduledEpochDay = day), 10, start - 1, zone).isEmpty())
    }

    @Test fun leadIncludesTravelTime() {
        val task = TaskEntity(title = "Class", status = TaskStatus.PLANNED, scheduledEpochDay = day, startMinute = 600, travelMin = 15)
        val times = computeReminderTimes(task, 10, start - 60 * 60_000L, zone)
        assertEquals(start - 25 * 60_000L, times.first { it.kind == ReminderKind.LEAD }.atMillis)
    }

    @Test fun pastTimesAreSkipped() {
        val times = computeReminderTimes(TaskEntity(title = "Study", status = TaskStatus.PLANNED, scheduledEpochDay = day, startMinute = 600), 10, start + 30 * 60_000L, zone)
        assertTrue(times.all { it.atMillis > start + 30 * 60_000L })
        assertTrue(times.none { it.kind == ReminderKind.START || it.kind == ReminderKind.LEAD || it.kind == ReminderKind.NUDGE })
    }
}

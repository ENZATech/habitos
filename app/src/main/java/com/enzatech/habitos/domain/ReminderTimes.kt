package com.enzatech.habitos.domain

import com.enzatech.habitos.data.db.TaskEntity
import com.enzatech.habitos.data.db.TaskStatus
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class ReminderKind { LEAD, START, NUDGE, WRAP_UP }
data class ReminderTime(val kind: ReminderKind, val atMillis: Long)

fun computeReminderTimes(task: TaskEntity, reminderLeadMin: Int, nowMillis: Long, zone: ZoneId = ZoneId.systemDefault()): List<ReminderTime> {
    val day = task.scheduledEpochDay ?: return emptyList()
    val minute = task.startMinute ?: return emptyList()
    if (task.status != TaskStatus.PLANNED || !task.reminderEnabled) return emptyList()
    val start = LocalDate.ofEpochDay(day).atStartOfDay(zone).plusMinutes(minute.toLong()).toInstant().toEpochMilli()
    val candidates = listOf(
        ReminderTime(ReminderKind.LEAD, start - (reminderLeadMin + task.travelMin) * 60_000L),
        ReminderTime(ReminderKind.START, start),
        ReminderTime(ReminderKind.NUDGE, start + 10 * 60_000L),
        ReminderTime(ReminderKind.WRAP_UP, start + task.durationMin * 60_000L - 10 * 60_000L),
    )
    return candidates.filter { it.atMillis > nowMillis }.distinctBy { it.kind }
}

fun reminderInstant(epochMillis: Long): Instant = Instant.ofEpochMilli(epochMillis)

package com.enzatech.habitos.domain

import com.enzatech.habitos.data.db.TaskEntity
import com.enzatech.habitos.data.db.TaskStatus
import com.enzatech.habitos.data.db.TaskDao
import java.time.LocalDate

fun rolloverTasks(tasks: List<TaskEntity>, todayEpochDay: Long): List<TaskEntity> = tasks.map { task ->
    if (task.status == TaskStatus.PLANNED && task.scheduledEpochDay != null && task.scheduledEpochDay < todayEpochDay) {
        task.copy(scheduledEpochDay = todayEpochDay, startMinute = null, rolledOverCount = task.rolledOverCount + 1)
    } else task
}

class RolloverUseCase(private val taskDao: TaskDao) {
    suspend fun run(todayEpochDay: Long = LocalDate.now().toEpochDay()): List<TaskEntity> {
        val moved = rolloverTasks(taskDao.overduePlanned(todayEpochDay), todayEpochDay)
        moved.forEach { taskDao.update(it) }
        return moved
    }
}

fun selectBadDayTasks(tasks: List<TaskEntity>): List<TaskEntity> {
    val planned = tasks.filter { it.status == TaskStatus.PLANNED }
    val bigThree = planned.filter { it.isBig3 }.take(3)
    return if (bigThree.isNotEmpty()) bigThree else planned.sortedWith(compareBy<TaskEntity> { it.startMinute == null }.thenBy { it.startMinute }).take(3)
}

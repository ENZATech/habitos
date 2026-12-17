package com.enzatech.habitos.data.repo

import com.enzatech.habitos.data.db.TaskDao
import com.enzatech.habitos.data.db.TaskEntity
import kotlinx.coroutines.flow.Flow

class TaskRepository(private val dao: TaskDao) {
    fun inbox(): Flow<List<TaskEntity>> = dao.inbox()
    fun forDay(epochDay: Long): Flow<List<TaskEntity>> = dao.forDate(epochDay)
    fun openBefore(epochDay: Long): Flow<List<TaskEntity>> = dao.openBefore(epochDay)
    fun subtasks(parentId: Long): Flow<List<TaskEntity>> = dao.subtasks(parentId)
    fun planned(): Flow<List<TaskEntity>> = dao.allPlanned()
    suspend fun save(task: TaskEntity): Long = if (task.id == 0L) dao.insert(task) else task.id.also { dao.update(task) }
    suspend fun delete(id: Long) = dao.delete(id)
}

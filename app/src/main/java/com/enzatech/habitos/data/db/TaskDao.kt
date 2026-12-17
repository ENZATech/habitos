package com.enzatech.habitos.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE status = 'INBOX' ORDER BY createdAtMillis DESC") fun inbox(): Flow<List<TaskEntity>>
    @Query("SELECT * FROM tasks WHERE scheduledEpochDay = :day AND status IN ('PLANNED','DONE') ORDER BY startMinute IS NULL, startMinute") fun day(day: Long): Flow<List<TaskEntity>>
    @Query("SELECT * FROM tasks WHERE scheduledEpochDay = :day AND isBig3 = 1 AND status = 'PLANNED'") fun bigThree(day: Long): Flow<List<TaskEntity>>
    @Query("SELECT * FROM tasks WHERE scheduledEpochDay = :day AND status IN ('PLANNED','DONE') ORDER BY startMinute IS NULL, startMinute") fun forDate(day: Long): Flow<List<TaskEntity>>
    @Query("SELECT * FROM tasks WHERE status = 'PLANNED' ORDER BY scheduledEpochDay, startMinute") fun allPlanned(): Flow<List<TaskEntity>>
    @Insert suspend fun insert(task: TaskEntity): Long
    @Update suspend fun update(task: TaskEntity)
    @Query("DELETE FROM tasks WHERE id = :id") suspend fun delete(id: Long)
}

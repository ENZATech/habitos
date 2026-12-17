package com.enzatech.habitos.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks") suspend fun exportAll(): List<TaskEntity>
    @Query("DELETE FROM tasks") suspend fun clearAll()
    @Insert suspend fun insertAll(tasks: List<TaskEntity>)
    @Query("SELECT * FROM tasks WHERE status = 'INBOX' ORDER BY createdAtMillis DESC") fun inbox(): Flow<List<TaskEntity>>
    @Query("SELECT * FROM tasks WHERE scheduledEpochDay = :day AND status IN ('PLANNED','DONE') ORDER BY startMinute IS NULL, startMinute") fun day(day: Long): Flow<List<TaskEntity>>
    @Query("SELECT * FROM tasks WHERE scheduledEpochDay = :day AND isBig3 = 1 AND status = 'PLANNED'") fun bigThree(day: Long): Flow<List<TaskEntity>>
    @Query("SELECT * FROM tasks WHERE scheduledEpochDay = :day AND status IN ('PLANNED','DONE') ORDER BY startMinute IS NULL, startMinute") fun forDate(day: Long): Flow<List<TaskEntity>>
    @Query("SELECT * FROM tasks WHERE status = 'PLANNED' ORDER BY scheduledEpochDay, startMinute") fun allPlanned(): Flow<List<TaskEntity>>
    @Query("SELECT * FROM tasks WHERE status = 'PLANNED' AND scheduledEpochDay < :day") suspend fun overduePlanned(day: Long): List<TaskEntity>
    @Query("SELECT * FROM tasks WHERE scheduledEpochDay = :day AND status IN ('PLANNED','DONE') ORDER BY startMinute IS NULL, startMinute") suspend fun tasksForDay(day: Long): List<TaskEntity>
    @Query("SELECT * FROM tasks WHERE scheduledEpochDay >= :startDay AND scheduledEpochDay < :endDay AND status = 'DONE'") suspend fun doneBetween(startDay: Long, endDay: Long): List<TaskEntity>
    @Query("SELECT COUNT(*) FROM tasks WHERE status = 'DONE'") suspend fun completedCount(): Int
    @Query("SELECT * FROM tasks WHERE status = 'PLANNED' AND scheduledEpochDay >= :startDay AND scheduledEpochDay < :endDay ORDER BY scheduledEpochDay, startMinute") suspend fun plannedBetween(startDay: Long, endDay: Long): List<TaskEntity>
    @Query("SELECT * FROM tasks WHERE status = 'PLANNED' AND reminderEnabled = 1 AND scheduledEpochDay IS NOT NULL AND startMinute IS NOT NULL") suspend fun reminderTasks(): List<TaskEntity>
    @Query("SELECT * FROM tasks WHERE status = 'PLANNED' AND scheduledEpochDay < :day ORDER BY scheduledEpochDay") fun openBefore(day: Long): Flow<List<TaskEntity>>
    @Query("SELECT * FROM tasks WHERE parentTaskId = :parentId ORDER BY createdAtMillis") fun subtasks(parentId: Long): Flow<List<TaskEntity>>
    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1") suspend fun getById(id: Long): TaskEntity?
    @Insert suspend fun insert(task: TaskEntity): Long
    @Insert suspend fun insertRestorable(task: TaskEntity): Long
    @Update suspend fun update(task: TaskEntity)
    @Query("DELETE FROM tasks WHERE id = :id") suspend fun delete(id: Long)
}

@Dao
interface AreaDao {
    @Query("SELECT * FROM life_areas") suspend fun exportAll(): List<LifeAreaEntity>
    @Query("DELETE FROM life_areas") suspend fun clearAll()
    @Insert suspend fun insertAllForRestore(areas: List<LifeAreaEntity>)
    @Query("SELECT * FROM life_areas ORDER BY sortOrder") fun observeAll(): Flow<List<LifeAreaEntity>>
    @Insert(onConflict = androidx.room.OnConflictStrategy.IGNORE) suspend fun insertAll(areas: List<LifeAreaEntity>)
}

data class RoutineWithSteps(
    @androidx.room.Embedded val routine: RoutineEntity,
    @androidx.room.Relation(parentColumn = "id", entityColumn = "routineId") val steps: List<RoutineStepEntity>,
)

@Dao
interface RoutineDao {
    @Query("SELECT * FROM routines") suspend fun exportRoutines(): List<RoutineEntity>
    @Query("SELECT * FROM routine_steps") suspend fun exportSteps(): List<RoutineStepEntity>
    @Query("SELECT * FROM routine_logs") suspend fun exportLogs(): List<RoutineLogEntity>
    @Query("DELETE FROM routine_logs") suspend fun clearLogs()
    @Query("DELETE FROM routine_steps") suspend fun clearSteps()
    @Query("DELETE FROM routines") suspend fun clearRoutines()
    @Insert suspend fun insertRoutines(items: List<RoutineEntity>)
    @Insert suspend fun insertSteps(items: List<RoutineStepEntity>)
    @Insert suspend fun insertLogs(items: List<RoutineLogEntity>)
    @androidx.room.Transaction
    @Query("SELECT * FROM routines WHERE isActive = 1 ORDER BY name") fun activeWithSteps(): Flow<List<RoutineWithSteps>>
    @Query("SELECT * FROM routines ORDER BY name") fun all(): Flow<List<RoutineEntity>>
    @Query("SELECT * FROM routines WHERE isActive = 1 AND startMinute IS NOT NULL") suspend fun reminderRoutines(): List<RoutineEntity>
    @Query("SELECT * FROM routines WHERE id = :id LIMIT 1") suspend fun getRoutine(id: Long): RoutineEntity?
    @Insert suspend fun insert(routine: RoutineEntity): Long
    @Update suspend fun update(routine: RoutineEntity)
    @Query("DELETE FROM routines WHERE id = :id") suspend fun delete(id: Long)
    @Query("SELECT * FROM routine_steps WHERE routineId = :routineId ORDER BY sortOrder") fun steps(routineId: Long): Flow<List<RoutineStepEntity>>
    @Insert suspend fun insertStep(step: RoutineStepEntity): Long
    @Update suspend fun updateStep(step: RoutineStepEntity)
    @Query("DELETE FROM routine_steps WHERE id = :id") suspend fun deleteStep(id: Long)
    @Query("DELETE FROM routine_steps WHERE routineId = :routineId") suspend fun deleteSteps(routineId: Long)
    @Query("SELECT * FROM routine_logs WHERE routineId = :routineId AND epochDay = :day LIMIT 1") suspend fun log(routineId: Long, day: Long): RoutineLogEntity?
    @Query("SELECT COUNT(*) FROM routine_logs WHERE finished = 1") suspend fun finishedCount(): Int
    @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE) suspend fun putLog(log: RoutineLogEntity)
}

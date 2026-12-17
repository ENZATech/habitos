package com.enzatech.habitos.data.repo

import com.enzatech.habitos.data.db.RoutineDao
import com.enzatech.habitos.data.db.RoutineEntity
import com.enzatech.habitos.data.db.RoutineLogEntity
import com.enzatech.habitos.data.db.RoutineStepEntity
import com.enzatech.habitos.data.db.RoutineWithSteps
import kotlinx.coroutines.flow.Flow

class RoutineRepository(private val dao: RoutineDao) {
    fun activeWithSteps(): Flow<List<RoutineWithSteps>> = dao.activeWithSteps()
    fun all(): Flow<List<RoutineEntity>> = dao.all()
    fun steps(routineId: Long): Flow<List<RoutineStepEntity>> = dao.steps(routineId)
    suspend fun save(routine: RoutineEntity): Long = if (routine.id == 0L) dao.insert(routine) else routine.id.also { dao.update(routine) }
    suspend fun saveStep(step: RoutineStepEntity): Long = if (step.id == 0L) dao.insertStep(step) else step.id.also { dao.updateStep(step) }
    suspend fun delete(id: Long) = dao.delete(id)
    suspend fun log(routineId: Long, epochDay: Long) = dao.log(routineId, epochDay)
    suspend fun saveLog(log: RoutineLogEntity) = dao.putLog(log)
}

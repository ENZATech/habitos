package com.enzatech.habitos.data.backup

import com.enzatech.habitos.data.db.*
import com.enzatech.habitos.data.prefs.AppSettings
import com.enzatech.habitos.data.prefs.UserStats
import kotlinx.serialization.Serializable

@Serializable
data class BackupSnapshot(
    val formatVersion: Int = 1,
    val lifeAreas: List<LifeAreaEntity> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    val routines: List<RoutineEntity> = emptyList(),
    val routineSteps: List<RoutineStepEntity> = emptyList(),
    val routineLogs: List<RoutineLogEntity> = emptyList(),
    val focusSessions: List<FocusSessionEntity> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val stats: UserStats = UserStats(),
)

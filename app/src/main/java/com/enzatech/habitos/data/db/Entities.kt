package com.enzatech.habitos.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
enum class TaskStatus { INBOX, PLANNED, DONE, SKIPPED }
@Serializable
enum class FocusStatus { RUNNING, PAUSED, DONE, ABANDONED }

@Serializable
@Entity(tableName = "life_areas")
data class LifeAreaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorHex: String,
    val iconKey: String,
    val sortOrder: Int,
)

@Serializable
@Entity(tableName = "tasks", indices = [Index("scheduledEpochDay"), Index("status")])
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val areaId: Long? = null,
    // Transitional display label used by the current editor until it is backed by area selection.
    val area: String = "",
    val status: TaskStatus = TaskStatus.INBOX,
    val isBig3: Boolean = false,
    val scheduledEpochDay: Long? = null,
    val startMinute: Int? = null,
    val durationMin: Int = 25,
    val estimateMin: Int? = null,
    val travelMin: Int = 0,
    val parentTaskId: Long? = null,
    val rolledOverCount: Int = 0,
    val reminderEnabled: Boolean = true,
    val completedAtMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val areaId: Long? = null,
    val daysMask: Int = 0,
    val startMinute: Int? = null,
    val isEssential: Boolean = false,
    val isActive: Boolean = true,
)

@Serializable
@Entity(tableName = "routine_steps", indices = [Index("routineId")])
data class RoutineStepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val title: String,
    val durationMin: Int,
    val sortOrder: Int,
)

@Serializable
@Entity(tableName = "routine_logs", indices = [Index(value = ["routineId", "epochDay"], unique = true)])
data class RoutineLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val epochDay: Long,
    val completedStepIds: String = "",
    val finished: Boolean = false,
)

@Serializable
@Entity(tableName = "focus_sessions", indices = [Index("taskId")])
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long?,
    val taskTitle: String,
    val startedAtMillis: Long = System.currentTimeMillis(),
    val plannedMin: Int,
    val endAtMillis: Long,
    val status: FocusStatus = FocusStatus.RUNNING,
    val remainingMsWhenPaused: Long? = null,
)

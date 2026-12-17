package com.enzatech.habitos.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val status: String = "INBOX",
    val isBig3: Boolean = false,
    val scheduledEpochDay: Long? = null,
    val startMinute: Int? = null,
    val durationMin: Int = 25,
    val estimateMin: Int? = null,
    val area: String = "",
    val reminderEnabled: Boolean = true,
    val rolledOverCount: Int = 0,
    val completedAtMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long?,
    val taskTitle: String,
    val plannedMin: Int,
    val endAtMillis: Long,
    val status: String = "RUNNING",
    val remainingMsWhenPaused: Long? = null,
)

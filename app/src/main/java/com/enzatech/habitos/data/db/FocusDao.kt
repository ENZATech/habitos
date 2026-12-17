package com.enzatech.habitos.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FocusDao {
    @Query("SELECT * FROM focus_sessions") suspend fun exportAll(): List<FocusSessionEntity>
    @Query("DELETE FROM focus_sessions") suspend fun clearAll()
    @Insert suspend fun insertAll(items: List<FocusSessionEntity>)
    @Query("SELECT * FROM focus_sessions WHERE status IN ('RUNNING','PAUSED','DONE') ORDER BY id DESC LIMIT 1") fun active(): Flow<FocusSessionEntity?>
    @Query("SELECT COUNT(*) FROM focus_sessions WHERE status = 'DONE'") suspend fun completedCount(): Int
    @Insert suspend fun insert(session: FocusSessionEntity): Long
    @Update suspend fun update(session: FocusSessionEntity)
}

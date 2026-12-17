package com.enzatech.habitos.data.repo

import com.enzatech.habitos.data.db.FocusDao
import com.enzatech.habitos.data.db.FocusSessionEntity
import kotlinx.coroutines.flow.Flow

class FocusRepository(private val dao: FocusDao) {
    fun active(): Flow<FocusSessionEntity?> = dao.active()
    suspend fun start(session: FocusSessionEntity): Long = dao.insert(session)
    suspend fun update(session: FocusSessionEntity) = dao.update(session)
}

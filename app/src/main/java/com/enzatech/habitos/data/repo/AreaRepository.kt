package com.enzatech.habitos.data.repo

import com.enzatech.habitos.data.db.AreaDao
import com.enzatech.habitos.data.db.LifeAreaEntity
import kotlinx.coroutines.flow.Flow

class AreaRepository(private val dao: AreaDao) {
    fun observeAll(): Flow<List<LifeAreaEntity>> = dao.observeAll()
}

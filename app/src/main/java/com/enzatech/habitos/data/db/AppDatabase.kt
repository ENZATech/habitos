package com.enzatech.habitos.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [LifeAreaEntity::class, TaskEntity::class, RoutineEntity::class, RoutineStepEntity::class, RoutineLogEntity::class, FocusSessionEntity::class],
    version = 4,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun areaDao(): AreaDao
    abstract fun routineDao(): RoutineDao
    abstract fun focusDao(): FocusDao

}

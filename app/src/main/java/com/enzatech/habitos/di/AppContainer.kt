package com.enzatech.habitos.di

import android.content.Context
import androidx.room.Room
import com.enzatech.habitos.data.db.AppDatabase
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.enzatech.habitos.data.db.LifeAreaEntity
import com.enzatech.habitos.data.repo.*
import com.enzatech.habitos.data.prefs.SettingsStore
import com.enzatech.habitos.data.prefs.StatsStore
import com.enzatech.habitos.notifications.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val database: AppDatabase = Room.databaseBuilder(context, AppDatabase::class.java, "habitos.db")
        .addCallback(object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                applicationScope.launch {
                    database.areaDao().insertAll(defaultAreas)
                }
            }
        })
        .fallbackToDestructiveMigration().build()

    val taskRepository by lazy { TaskRepository(database.taskDao()) }
    val areaRepository by lazy { AreaRepository(database.areaDao()) }
    val routineRepository by lazy { RoutineRepository(database.routineDao()) }
    val focusRepository by lazy { FocusRepository(database.focusDao()) }
    val settingsStore = SettingsStore(context.applicationContext)
    val statsStore = StatsStore(context.applicationContext)
    val reminderScheduler = ReminderScheduler(context.applicationContext)

    private companion object {
        val defaultAreas = listOf(
            LifeAreaEntity(name = "Study", colorHex = "#7C9BE8", iconKey = "study", sortOrder = 0),
            LifeAreaEntity(name = "Health", colorHex = "#4FAE87", iconKey = "health", sortOrder = 1),
            LifeAreaEntity(name = "Social", colorHex = "#E58AA8", iconKey = "social", sortOrder = 2),
            LifeAreaEntity(name = "Chores", colorHex = "#9A93D6", iconKey = "chores", sortOrder = 3),
            LifeAreaEntity(name = "Rest", colorHex = "#5DB5B0", iconKey = "rest", sortOrder = 4),
            LifeAreaEntity(name = "Fun", colorHex = "#E9A93B", iconKey = "fun", sortOrder = 5),
        )
    }
}

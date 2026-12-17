package com.enzatech.habitos

import android.app.Application
import com.enzatech.habitos.di.AppContainer
import com.enzatech.habitos.notifications.NotificationChannels
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class HabitOSApp : Application() {
    lateinit var container: AppContainer
        private set
    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationChannels.create(this)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            val lead = container.settingsStore.settings.first().reminderLeadMin
            container.database.taskDao().reminderTasks().forEach { container.reminderScheduler.scheduleFor(it, lead) }
            container.database.routineDao().reminderRoutines().forEach { container.reminderScheduler.scheduleRoutine(it) }
        }
    }
}

package com.enzatech.habitos

import android.app.Application
import com.enzatech.habitos.di.AppContainer
import com.enzatech.habitos.notifications.NotificationChannels
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.enzatech.habitos.work.RolloverWorker
import com.enzatech.habitos.work.WeeklyResetWorker
import java.util.concurrent.TimeUnit

class HabitOSApp : Application() {
    lateinit var container: AppContainer
        private set
    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationChannels.create(this)
        WorkManager.getInstance(this).enqueueUniquePeriodicWork("daily-rollover", ExistingPeriodicWorkPolicy.KEEP, PeriodicWorkRequestBuilder<RolloverWorker>(24, TimeUnit.HOURS).build())
        WeeklyResetWorker.schedule(this)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            com.enzatech.habitos.domain.RolloverUseCase(container.database.taskDao()).run().forEach { container.reminderScheduler.cancelFor(it.id) }
            val lead = container.settingsStore.settings.first().reminderLeadMin
            container.database.taskDao().reminderTasks().forEach { container.reminderScheduler.scheduleFor(it, lead) }
            container.database.routineDao().reminderRoutines().forEach { container.reminderScheduler.scheduleRoutine(it) }
        }
    }
}

package com.enzatech.habitos.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.enzatech.habitos.HabitOSApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as HabitOSApp
                val lead = app.container.settingsStore.settings.first().reminderLeadMin
                app.container.database.taskDao().reminderTasks().forEach { app.container.reminderScheduler.scheduleFor(it, lead) }
                app.container.database.routineDao().reminderRoutines().forEach { app.container.reminderScheduler.scheduleRoutine(it) }
            } finally { pending.finish() }
        }
    }
}

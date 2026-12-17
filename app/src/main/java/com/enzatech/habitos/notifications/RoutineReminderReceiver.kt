package com.enzatech.habitos.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.enzatech.habitos.R
import com.enzatech.habitos.HabitOSApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class RoutineReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (android.os.Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            val name = intent.getStringExtra("routineName") ?: context.getString(R.string.app_name)
            val id = intent.getLongExtra("routineId", 0).hashCode()
            val notification = NotificationCompat.Builder(context, NotificationChannels.REMINDERS)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(name)
                .setContentText(context.getString(R.string.routine_start_reminder))
                .setAutoCancel(true).build()
            NotificationManagerCompat.from(context).notify(id, notification)
        }
        val routineId = intent.getLongExtra("routineId", -1)
        if (routineId > 0) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val app = context.applicationContext as HabitOSApp
                    app.container.database.routineDao().getRoutine(routineId)?.let(app.container.reminderScheduler::scheduleRoutine)
                } finally { pending.finish() }
            }
        }
    }
}

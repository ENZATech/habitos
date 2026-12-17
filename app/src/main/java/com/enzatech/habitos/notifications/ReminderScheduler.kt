package com.enzatech.habitos.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import android.content.pm.PackageManager
import com.enzatech.habitos.R
import android.os.Build
import com.enzatech.habitos.data.db.TaskEntity
import com.enzatech.habitos.domain.computeReminderTimes

class ReminderScheduler(private val context: Context) {
    private val alarms = context.getSystemService(AlarmManager::class.java)

    fun scheduleFor(task: TaskEntity, leadMin: Int = 10) {
        cancelFor(task.id)
        computeReminderTimes(task, leadMin, System.currentTimeMillis()).forEach { time ->
            val intent = Intent(context, ReminderReceiver::class.java).apply {
                action = ACTION_REMINDER
                putExtra(EXTRA_TASK_ID, task.id)
                putExtra(EXTRA_TITLE, task.title)
                putExtra(EXTRA_KIND, time.kind.name)
                putExtra(EXTRA_DURATION, task.durationMin)
            }
            val pi = PendingIntent.getBroadcast(context, requestCode(task.id, time.kind.name), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time.atMillis, pi)
            else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time.atMillis, pi)
        }
    }

    fun cancelFor(taskId: Long) {
        com.enzatech.habitos.domain.ReminderKind.entries.forEach { kind ->
            val intent = Intent(context, ReminderReceiver::class.java).apply { action = ACTION_REMINDER }
            PendingIntent.getBroadcast(context, requestCode(taskId, kind.name), intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)?.let(alarms::cancel)
        }
    }

    fun notifyFocusFinished(taskId: Long, title: String) {
        if (android.os.Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val open = PendingIntent.getActivity(context, taskId.hashCode(), Intent(context, com.enzatech.habitos.MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, NotificationChannels.FOCUS)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(context.getString(R.string.focus_finished_title))
            .setContentText(context.getString(R.string.focus_finished_message, title))
            .setContentIntent(open).setAutoCancel(true).build()
        NotificationManagerCompat.from(context).notify(taskId.hashCode(), notification)
    }

    companion object {
        const val ACTION_REMINDER = "com.enzatech.habitos.REMINDER"
        const val ACTION_START = "com.enzatech.habitos.REMINDER_START"
        const val ACTION_SNOOZE = "com.enzatech.habitos.REMINDER_SNOOZE"
        const val ACTION_SKIP = "com.enzatech.habitos.REMINDER_SKIP"
        const val EXTRA_TASK_ID = "taskId"
        const val EXTRA_TITLE = "taskTitle"
        const val EXTRA_KIND = "kind"
        const val EXTRA_DURATION = "durationMin"
        fun requestCode(id: Long, kind: String) = 31 * id.hashCode() + kind.hashCode()
    }
}

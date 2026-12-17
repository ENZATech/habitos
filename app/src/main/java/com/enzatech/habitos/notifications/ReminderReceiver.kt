package com.enzatech.habitos.notifications

import android.app.AlarmManager
import android.app.Notification
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.enzatech.habitos.HabitOSApp
import com.enzatech.habitos.MainActivity
import com.enzatech.habitos.R
import com.enzatech.habitos.data.db.TaskStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(ReminderScheduler.EXTRA_TASK_ID, -1L)
        if (taskId < 0) return
        when (intent.action) {
            ReminderScheduler.ACTION_START -> {
                val open = Intent(context, MainActivity::class.java).putExtra(ReminderScheduler.EXTRA_TASK_ID, taskId).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                context.startActivity(open)
            }
            ReminderScheduler.ACTION_SNOOZE -> {
                val snoozeIntent = Intent(context, ReminderReceiver::class.java).apply {
                    action = ReminderScheduler.ACTION_REMINDER
                    putExtras(intent)
                    putExtra(ReminderScheduler.EXTRA_KIND, "SNOOZE")
                }
                val pi = PendingIntent.getBroadcast(context, ReminderScheduler.requestCode(taskId, "SNOOZE"), snoozeIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                context.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + 5 * 60_000L, pi)
            }
            ReminderScheduler.ACTION_SKIP -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val app = context.applicationContext as HabitOSApp
                        app.container.database.taskDao().getById(taskId)?.let { app.container.database.taskDao().update(it.copy(status = TaskStatus.SKIPPED)) }
                        app.container.reminderScheduler.cancelFor(taskId)
                    } finally { pending.finish() }
                }
            }
            else -> showNotification(context, intent, taskId)
        }
    }

    private fun showNotification(context: Context, intent: Intent, taskId: Long) {
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: context.getString(R.string.app_name)
        val kind = intent.getStringExtra(ReminderScheduler.EXTRA_KIND).orEmpty()
        val text = when (kind) {
            "LEAD" -> context.getString(R.string.reminder_lead, title)
            "START" -> context.getString(R.string.reminder_start, title)
            "NUDGE" -> context.getString(R.string.reminder_nudge, title)
            "WRAP_UP" -> context.getString(R.string.reminder_wrap_up)
            else -> context.getString(R.string.reminder_snoozed, title)
        }
        val start = actionPending(context, taskId, ReminderScheduler.ACTION_START, "START")
        val snooze = actionPending(context, taskId, ReminderScheduler.ACTION_SNOOZE, "SNOOZE")
        val skip = actionPending(context, taskId, ReminderScheduler.ACTION_SKIP, "SKIP")
        val notification: Notification = NotificationCompat.Builder(context, NotificationChannels.REMINDERS)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(start)
            .addAction(0, context.getString(R.string.reminder_action_start), start)
            .addAction(0, context.getString(R.string.reminder_action_snooze), snooze)
            .addAction(0, context.getString(R.string.reminder_action_skip), skip)
            .build()
        if (Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            NotificationManagerCompat.from(context).notify(ReminderScheduler.requestCode(taskId, kind), notification)
        }
    }

    private fun actionPending(context: Context, taskId: Long, action: String, suffix: String): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            this.action = action
            putExtra(ReminderScheduler.EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getBroadcast(context, ReminderScheduler.requestCode(taskId, suffix), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
}

package com.enzatech.habitos.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

object NotificationChannels {
    const val REMINDERS = "reminders"
    const val FOCUS = "focus"
    const val SUMMARY = "summary"

    fun create(context: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(REMINDERS, "Task reminders", NotificationManager.IMPORTANCE_HIGH))
            manager.createNotificationChannel(NotificationChannel(FOCUS, "Focus sessions", NotificationManager.IMPORTANCE_DEFAULT))
            manager.createNotificationChannel(NotificationChannel(SUMMARY, "Gentle summaries", NotificationManager.IMPORTANCE_LOW))
        }
    }
}

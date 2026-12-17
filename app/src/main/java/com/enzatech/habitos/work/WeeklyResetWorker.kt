package com.enzatech.habitos.work

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.enzatech.habitos.MainActivity
import com.enzatech.habitos.R
import com.enzatech.habitos.notifications.NotificationChannels
import java.time.Duration
import java.time.LocalDateTime
import java.time.DayOfWeek

class WeeklyResetWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (android.os.Build.VERSION.SDK_INT < 33 || applicationContext.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            val open = PendingIntent.getActivity(applicationContext, 9001, Intent(applicationContext, MainActivity::class.java).putExtra("weeklyReset", true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val notification = NotificationCompat.Builder(applicationContext, NotificationChannels.SUMMARY)
                .setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle(applicationContext.getString(R.string.weekly_reset_title))
                .setContentText(applicationContext.getString(R.string.weekly_reset_message)).setContentIntent(open).setAutoCancel(true).build()
            NotificationManagerCompat.from(applicationContext).notify(9001, notification)
        }
        schedule(applicationContext)
        return Result.success()
    }

    companion object {
        fun schedule(context: Context) {
            val now = LocalDateTime.now()
            var next = now.with(DayOfWeek.SUNDAY).withHour(18).withMinute(0).withSecond(0).withNano(0)
            if (!next.isAfter(now)) next = next.plusWeeks(1)
            val request = androidx.work.OneTimeWorkRequestBuilder<WeeklyResetWorker>().setInitialDelay(Duration.between(now, next)).build()
            androidx.work.WorkManager.getInstance(context).enqueueUniqueWork("weekly-reset", androidx.work.ExistingWorkPolicy.REPLACE, request)
        }
    }
}

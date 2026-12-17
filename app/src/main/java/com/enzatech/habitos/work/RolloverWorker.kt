package com.enzatech.habitos.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.enzatech.habitos.HabitOSApp
import com.enzatech.habitos.domain.RolloverUseCase

class RolloverWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as HabitOSApp
        RolloverUseCase(app.container.database.taskDao()).run().forEach { app.container.reminderScheduler.cancelFor(it.id) }
        return Result.success()
    }
}

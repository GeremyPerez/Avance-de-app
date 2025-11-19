package com.example.focusaula.notifications

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.focusaula.StudyTask
import java.util.concurrent.TimeUnit

object NotificationScheduler {

    fun scheduleForTasks(
        context: Context,
        tasks: List<StudyTask>,
        leadMinutes: Int
    ) {
        val workManager = WorkManager.getInstance(context)
        workManager.cancelAllWorkByTag(NotificationWorker.TAG)

        val now = System.currentTimeMillis()
        val leadMillis = TimeUnit.MINUTES.toMillis(leadMinutes.toLong())

        tasks.filter { !it.done && it.dueAtMillis > now }
            .forEach { task ->
                val triggerAt = (task.dueAtMillis - leadMillis).coerceAtLeast(now)
                val delay = triggerAt - now
                val data = workDataOf(
                    NotificationWorker.KEY_TASK_ID to task.id,
                    NotificationWorker.KEY_TASK_SUBJECT to task.subject,
                    NotificationWorker.KEY_TASK_DUE_AT to task.dueAtMillis
                )
                val request = OneTimeWorkRequestBuilder<NotificationWorker>()
                    .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                    .addTag(NotificationWorker.TAG)
                    .setInputData(data)
                    .build()

                workManager.enqueueUniqueWork(
                    "${NotificationWorker.TAG}_${task.id}",
                    ExistingWorkPolicy.REPLACE,
                    request
                )
            }
    }

    fun cancelAll(context: Context) {
        WorkManager.getInstance(context).cancelAllWorkByTag(NotificationWorker.TAG)
    }
}

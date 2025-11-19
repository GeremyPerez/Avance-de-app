package com.example.focusaula.notifications

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.runBlocking

class NotificationWorker(appContext: Context, params: WorkerParameters) : Worker(appContext, params) {

    override fun doWork(): Result {
        val prefs = NotificationPreferences(applicationContext)
        val settings = runBlocking { prefs.current() }
        if (!settings.enabled) return Result.success()

        val subject = inputData.getString(KEY_TASK_SUBJECT) ?: return Result.failure()
        val taskId = inputData.getLong(KEY_TASK_ID, System.currentTimeMillis())
        val dueAt = inputData.getLong(KEY_TASK_DUE_AT, -1L)
        val formatter = DateTimeFormatter.ofPattern("dd/MM HH:mm")
        val dueText = if (dueAt > 0) {
            Instant.ofEpochMilli(dueAt).atZone(ZoneId.systemDefault()).format(formatter)
        } else {
            ""
        }
        val body = if (dueText.isNotEmpty()) {
            "Para $dueText"
        } else {
            "Tienes una tarea proxima"
        }
        NotificationUtils.notifySimple(
            context = applicationContext,
            id = taskId.hashCode(),
            title = subject,
            text = body
        )
        return Result.success()
    }

    companion object {
        const val KEY_TASK_SUBJECT = "KEY_TASK_SUBJECT"
        const val KEY_TASK_ID = "KEY_TASK_ID"
        const val KEY_TASK_DUE_AT = "KEY_TASK_DUE_AT"
        const val TAG = "task_notifications"
    }
}

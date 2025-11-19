package com.example.focusaula.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.focusaula.AppDatabase
import com.example.focusaula.MainActivity
import com.example.focusaula.R
import com.example.focusaula.TaskEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

class UpcomingTasksWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id ->
            val tasks = loadUpcomingTasks(context)
            val views = buildRemoteViews(context, tasks)
            manager.updateAppWidget(id, views)
        }
    }

    private fun loadUpcomingTasks(context: Context): List<TaskEntity> = runBlocking {
        withContext(Dispatchers.IO) {
            AppDatabase.getInstance(context).taskDao().getUpcoming(3)
        }
    }

    private fun buildRemoteViews(context: Context, tasks: List<TaskEntity>): RemoteViews {
        val formatter = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
        val lines = tasks.take(3).map { task ->
            val formatted = formatter.format(Date(task.dueAtMillis))
            "• ${task.subject} — $formatted"
        }
        val placeholders = mutableListOf("—", "—", "—")
        lines.forEachIndexed { index, text ->
            if (index < placeholders.size) placeholders[index] = text
        }

        val views = RemoteViews(context.packageName, R.layout.widget_upcoming_tasks)
        views.setTextViewText(R.id.taskLine1, placeholders[0])
        views.setTextViewText(R.id.taskLine2, placeholders[1])
        views.setTextViewText(R.id.taskLine3, placeholders[2])

        val intent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widgetTitle, pendingIntent)
        return views
    }
}

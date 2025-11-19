package com.example.agendaestudio.data

import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

class TaskRepository(private val taskDao: TaskDao) {

    fun getAllTasks(): Flow<List<StudyTask>> = taskDao.getAllTasks()

    fun getTasksForToday(): Flow<List<StudyTask>> {
        val startOfDay = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val endOfDay = startOfDay + ChronoUnit.DAYS.duration.toMillis()
        return taskDao.getTasksForToday(startOfDay, endOfDay)
    }

    fun getTasksForTomorrow(): Flow<List<StudyTask>> {
        val startOfTomorrow = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val endOfTomorrow = startOfTomorrow + ChronoUnit.DAYS.duration.toMillis()
        return taskDao.getTasksForTomorrow(startOfTomorrow, endOfTomorrow)
    }

    fun getTasksForThisWeek(): Flow<List<StudyTask>> {
        val startOfWeek = LocalDate.now().with(java.time.DayOfWeek.MONDAY).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val endOfWeek = startOfWeek + ChronoUnit.WEEKS.duration.toMillis()
        return taskDao.getTasksForThisWeek(startOfWeek, endOfWeek)
    }

    fun getOverdueTasks(): Flow<List<StudyTask>> {
        val now = System.currentTimeMillis()
        return taskDao.getOverdueTasks(now)
    }

    fun getTasksByPriority(priority: Priority): Flow<List<StudyTask>> {
        return taskDao.getTasksByPriority(priority)
    }

    suspend fun add(subject: String, dueAtMillis: Long, priority: Priority) {
        val task = StudyTask(subject = subject, dueAtMillis = dueAtMillis, priority = priority)
        taskDao.insert(task)
    }

    suspend fun delete(id: Long) {
        taskDao.deleteById(id)
    }

    suspend fun toggleDone(task: StudyTask) {
        taskDao.update(task.copy(done = !task.done))
    }

    fun getUpcomingTasks(): List<StudyTask> = taskDao.getUpcomingTasks()
}

package com.example.agendaestudio.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

enum class Priority { ALTA, MEDIA, BAJA }

@Entity(tableName = "tasks")
data class StudyTask(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val dueAtMillis: Long,
    val priority: Priority,
    val done: Boolean = false
)

class PriorityConverter {
    @TypeConverter
    fun toPriority(value: String) = enumValueOf<Priority>(value)

    @TypeConverter
    fun fromPriority(value: Priority) = value.name
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY done ASC, dueAtMillis ASC, CASE priority WHEN 'ALTA' THEN 0 WHEN 'MEDIA' THEN 1 ELSE 2 END ASC")
    fun getAllTasks(): Flow<List<StudyTask>>

    @Query("SELECT * FROM tasks WHERE dueAtMillis >= :startOfDay AND dueAtMillis < :endOfDay")
    fun getTasksForToday(startOfDay: Long, endOfDay: Long): Flow<List<StudyTask>>

    @Query("SELECT * FROM tasks WHERE dueAtMillis >= :startOfDay AND dueAtMillis < :endOfDay")
    fun getTasksForTomorrow(startOfDay: Long, endOfDay: Long): Flow<List<StudyTask>>

    @Query("SELECT * FROM tasks WHERE dueAtMillis >= :startOfWeek AND dueAtMillis < :endOfWeek")
    fun getTasksForThisWeek(startOfWeek: Long, endOfWeek: Long): Flow<List<StudyTask>>

    @Query("SELECT * FROM tasks WHERE dueAtMillis < :now AND done = 0")
    fun getOverdueTasks(now: Long): Flow<List<StudyTask>>

    @Query("SELECT * FROM tasks WHERE priority = :priority")
    fun getTasksByPriority(priority: Priority): Flow<List<StudyTask>>

    @Insert
    suspend fun insert(task: StudyTask)

    @Update
    suspend fun update(task: StudyTask)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM tasks WHERE done = 0 ORDER BY dueAtMillis ASC LIMIT 3")
    fun getUpcomingTasks(): List<StudyTask>
}

@Database(entities = [StudyTask::class], version = 1, exportSchema = false)
@TypeConverters(PriorityConverter::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
}

fun formatDateTime(millis: Long): String {
    val ldt = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDateTime()
    return ldt.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
}

package com.example.focusaula

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

const val DEFAULT_TASK_COLOR = "#FFB74D"

// ------------------ MODELOS -----------------------

enum class Priority { BAJA, MEDIA, ALTA }

data class StudyTask(
    val id: Long,
    val subject: String,
    val dueAtMillis: Long,
    val priority: Priority,
    val done: Boolean,
    val description: String = "",
    val colorHex: String = DEFAULT_TASK_COLOR,
    val needsSync: Boolean = false
)

// ------------------ ROOM ENTITY -------------------

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val dueAtMillis: Long,
    val priority: Priority,
    val done: Boolean = false,
    val description: String = "",
    val colorHex: String = DEFAULT_TASK_COLOR,
    val needsSync: Boolean = false
)

// Convertir enum Priority <-> String para Room
class Converters {

    @TypeConverter
    fun fromPriority(priority: Priority): String = priority.name

    @TypeConverter
    fun toPriority(value: String): Priority = Priority.valueOf(value)
}

// ------------------ DAO ---------------------------

@Dao
interface TaskDao {

    @Query("SELECT * FROM tasks ORDER BY dueAtMillis ASC")
    fun getAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE done = 0 ORDER BY dueAtMillis ASC LIMIT :limit")
    fun getUpcoming(limit: Int = 3): List<TaskEntity>

    @Insert
    suspend fun insert(task: TaskEntity): Long

    @Update
    suspend fun update(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE tasks SET needsSync = 0 WHERE needsSync = 1")
    suspend fun markAllSynced()
}

// ------------------ DATABASE ----------------------

@Database(
    entities = [TaskEntity::class],
    version = 4,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun taskDao(): TaskDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN description TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN colorHex TEXT NOT NULL DEFAULT '$DEFAULT_TASK_COLOR'")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN needsSync INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "focusaula.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}

// ------------------ REPOSITORY --------------------

class TaskRepository(private val dao: TaskDao) {

    val tasks: Flow<List<StudyTask>> =
        dao.getAll().map { list -> list.map { it.toDomain() } }

    suspend fun add(
        subject: String,
        description: String,
        dueAtMillis: Long,
        priority: Priority,
        colorHex: String,
        requiresSync: Boolean = false
    ) {
        dao.insert(
            TaskEntity(
                subject = subject,
                description = description,
                dueAtMillis = dueAtMillis,
                priority = priority,
                colorHex = colorHex,
                needsSync = requiresSync
            )
        )
    }

    suspend fun toggleDone(task: StudyTask, requiresSync: Boolean = false) {
        dao.update(
            TaskEntity(
                id = task.id,
                subject = task.subject,
                description = task.description,
                dueAtMillis = task.dueAtMillis,
                priority = task.priority,
                done = !task.done,
                colorHex = task.colorHex,
                needsSync = requiresSync || task.needsSync
            )
        )
    }

    suspend fun delete(id: Long) {
        dao.deleteById(id)
    }

    suspend fun update(task: StudyTask, requiresSync: Boolean = false) {
        dao.update(
            TaskEntity(
                id = task.id,
                subject = task.subject,
                description = task.description,
                dueAtMillis = task.dueAtMillis,
                priority = task.priority,
                done = task.done,
                colorHex = task.colorHex,
                needsSync = requiresSync || task.needsSync
            )
        )
    }

    suspend fun markAllSynced() {
        dao.markAllSynced()
    }
}

// ------------------ MAPEOS / INJECTION ------------

fun TaskEntity.toDomain(): StudyTask =
    StudyTask(
        id = id,
        subject = subject,
        dueAtMillis = dueAtMillis,
        priority = priority,
        done = done,
        description = description,
        colorHex = colorHex,
        needsSync = needsSync
    )

// función para crear el repositorio desde un Context
fun provideTaskRepository(context: Context): TaskRepository {
    val db = AppDatabase.getInstance(context)
    return TaskRepository(db.taskDao())
}

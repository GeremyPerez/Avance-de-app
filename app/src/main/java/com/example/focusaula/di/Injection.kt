package com.example.agendaestudio.di

import android.content.Context
import androidx.room.Room
import com.example.agendaestudio.data.AppDatabase
import com.example.agendaestudio.data.TaskRepository

object Injection {
    @Volatile
    private var database: AppDatabase? = null

    private fun provideDatabase(context: Context): AppDatabase {
        return database ?: synchronized(this) {
            database ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java, "task-database"
            ).build().also { database = it }
        }
    }

    fun provideRepository(context: Context): TaskRepository {
        return TaskRepository(provideDatabase(context).taskDao())
    }
}

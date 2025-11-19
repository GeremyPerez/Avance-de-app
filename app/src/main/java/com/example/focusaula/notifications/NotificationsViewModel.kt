package com.example.focusaula.notifications

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.focusaula.TaskRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NotificationsViewModel(
    private val preferences: NotificationPreferences,
    private val repository: TaskRepository,
    context: Context
) : ViewModel() {

    private val appContext = context.applicationContext
    private val settingsFlow = preferences.settings

    val settingsState = settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        NotificationSettings()
    )

    init {
        viewModelScope.launch {
            settingsFlow
                .combine(repository.tasks) { settings, tasks -> settings to tasks }
                .collectLatest { (settings, tasks) ->
                    if (settings.enabled) {
                        val totalMinutes = settings.leadMinutes + settings.daysBefore * 24 * 60
                        NotificationScheduler.scheduleForTasks(appContext, tasks, totalMinutes)
                    } else {
                        NotificationScheduler.cancelAll(appContext)
                    }
                }
        }
    }

    fun setEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setEnabled(enabled)
        }
    }

    fun setLeadMinutes(minutes: Int) {
        viewModelScope.launch {
            preferences.setLeadMinutes(minutes)
        }
    }

    fun setDaysBefore(days: Int) {
        viewModelScope.launch {
            preferences.setDaysBefore(days)
        }
    }
}

class NotificationsViewModelFactory(
    private val context: Context,
    private val repository: TaskRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(NotificationsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return NotificationsViewModel(
                preferences = NotificationPreferences(context.applicationContext),
                repository = repository,
                context = context.applicationContext
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

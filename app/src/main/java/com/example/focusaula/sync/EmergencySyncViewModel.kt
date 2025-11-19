package com.example.focusaula.sync

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.focusaula.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class EmergencyStatus(
    val isOffline: Boolean = false,
    val pendingSync: Int = 0,
    val isSyncing: Boolean = false
)

class EmergencySyncViewModel(
    context: Context,
    private val repository: TaskRepository
) : ViewModel() {

    private val monitor = NetworkMonitor(context.applicationContext)
    private val _isSyncing = MutableStateFlow(false)

    val status: StateFlow<EmergencyStatus> = combine(
        monitor.isConnected,
        repository.tasks,
        _isSyncing
    ) { connected, tasks, syncing ->
        val pending = tasks.count { it.needsSync }
        EmergencyStatus(
            isOffline = !connected,
            pendingSync = pending,
            isSyncing = syncing
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        EmergencyStatus()
    )

    init {
        viewModelScope.launch {
            monitor.isConnected.collectLatest { connected ->
                if (connected) {
                    syncPending()
                }
            }
        }
    }

    fun syncPending() {
        viewModelScope.launch {
            if (_isSyncing.value) return@launch
            _isSyncing.value = true
            repository.markAllSynced()
            _isSyncing.value = false
        }
    }

    override fun onCleared() {
        monitor.unregister()
        super.onCleared()
    }
}

class EmergencySyncViewModelFactory(
    private val context: Context,
    private val repository: TaskRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(EmergencySyncViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return EmergencySyncViewModel(context, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

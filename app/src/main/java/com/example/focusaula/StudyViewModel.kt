package com.example.focusaula

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class StudyViewModel(
    private val repository: TaskRepository
) : ViewModel() {

    // -------- ORDEN (tu lógica, aplicada sobre la lista de Room) --------

    private fun sortTasks(list: List<StudyTask>): List<StudyTask> =
        list.sortedWith(
            compareBy<StudyTask> { it.done }          // no hechos primero
                .thenBy { it.dueAtMillis }           // luego por fecha
                .thenBy {                            // luego por prioridad
                    when (it.priority) {
                        Priority.ALTA -> 0
                        Priority.MEDIA -> 1
                        Priority.BAJA -> 2
                    }
                }
        )

    // Room -> Flow<List<StudyTask>> -> StateFlow ordenado
    val tasks: StateFlow<List<StudyTask>> =
        repository.tasks
            .map { sortTasks(it) }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                emptyList()
            )

    // diálogo "Nueva tarea"
    var showAddDialog by mutableStateOf(false)

    // -------- CRUD --------

    var offlineMode by mutableStateOf(false)
        private set

    fun updateOfflineMode(enabled: Boolean) {
        offlineMode = enabled
    }

    fun add(subject: String, description: String, dueAtMillis: Long, priority: Priority, colorHex: String) {
        viewModelScope.launch {
            repository.add(
                subject = subject.trim(),
                description = description.trim(),
                dueAtMillis = dueAtMillis,
                priority = priority,
                colorHex = colorHex,
                requiresSync = offlineMode
            )
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            repository.delete(id)
        }
    }

    fun toggleDone(task: StudyTask) {
        viewModelScope.launch {
            repository.toggleDone(task, requiresSync = offlineMode)
        }
    }

    fun update(task: StudyTask) {
        viewModelScope.launch {
            repository.update(task, requiresSync = offlineMode)
        }
    }

    // -------- SECCIÓN DE ORDEN (la que querías conservar) --------

    var sortBy by mutableStateOf(SortBy.FECHA)
        private set

    var sortDir by mutableStateOf(SortDir.ASC)
        private set

    fun setSort(by: SortBy, dir: SortDir = sortDir) {
        sortBy = by
        sortDir = dir
        // por ahora no cambiamos la forma de ordenar,
        // pero puedes usar sortBy/sortDir dentro de sortTasks si quieres.
    }

    fun toggleSortDir() {
        sortDir = if (sortDir == SortDir.ASC) SortDir.DESC else SortDir.ASC
        // igual que arriba: si quieres que afecte de verdad,
        // se puede cambiar sortTasks para usar sortDir.
    }
}

// --------- FACTORY PARA USAR EN COMPOSE ----------

class StudyViewModelFactory(
    private val repository: TaskRepository
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(StudyViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return StudyViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

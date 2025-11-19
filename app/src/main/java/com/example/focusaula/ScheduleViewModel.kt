package com.example.focusaula

import android.content.Context
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class AppScreen { HORARIO, AGENDA, POMODORO, NOTIFICACIONES }

enum class WeekDay(val label: String) {
    LUNES("Lunes"), MARTES("Martes"), MIERCOLES("Miércoles"),
    JUEVES("Jueves"), VIERNES("Viernes"), SABADO("Sábado"), DOMINGO("Domingo");

    companion object {
        fun fromIndex(i: Int) = values()[i]
    }
}

data class Course(
    val id: Long = Random.nextLong(),
    val name: String,
    val day: WeekDay,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val room: String = "",
    val colorHex: String = DEFAULT_COURSE_COLOR
)

const val DEFAULT_SEMESTER = "2025-1"
const val DEFAULT_COURSE_COLOR = "#BBDEFB"

class ScheduleViewModel(private val repo: ScheduleRepository) : ViewModel() {

    // Semestre -> lista reactiva de cursos
    private val _semesters: MutableMap<String, SnapshotStateList<Course>> =
        mutableStateMapOf()

    val semesters: Map<String, List<Course>>
        get() = _semesters.mapValues { it.value } // exposición de solo lectura

    var currentSemester by mutableStateOf(DEFAULT_SEMESTER)
        private set

    val currentCourses: List<Course>
        get() = _semesters[currentSemester] ?: emptyList()

    init {
        viewModelScope.launch {
            val restored = repo.load()
            if (restored != null) {
                restore(restored)
            } else {
                ensureSemester(DEFAULT_SEMESTER)
                persistSnapshot()
            }
        }
    }

    private fun restore(state: ScheduleState) {
        _semesters.clear()
        state.semesters.forEach { (name, courses) ->
            _semesters[name] = mutableStateListOf<Course>().apply { addAll(courses) }
        }
        if (_semesters.isEmpty()) {
            ensureSemester(DEFAULT_SEMESTER)
        }
        currentSemester = if (_semesters.containsKey(state.currentSemester)) {
            state.currentSemester
        } else {
            _semesters.keys.first()
        }
    }

    private fun ensureSemester(name: String) {
        if (_semesters[name] == null) {
            _semesters[name] = mutableStateListOf()
        }
    }

    fun switchSemester(name: String) {
        ensureSemester(name)
        currentSemester = name
        persistSnapshot()
    }

    fun addCourse(c: Course) {
        ensureSemester(currentSemester)
        _semesters[currentSemester]!!.add(c)
        persistSnapshot()
    }

    fun deleteCourse(id: Long) {
        val removed = _semesters[currentSemester]?.removeAll { it.id == id } ?: false
        if (removed) persistSnapshot()
    }

    fun updateCourse(updated: Course) {
        val list = _semesters[currentSemester] ?: return
        val idx = list.indexOfFirst { it.id == updated.id }
        if (idx >= 0) {
            list[idx] = updated
            persistSnapshot()
        }
    }

    fun deleteSemester(name: String): Boolean {
        if (!_semesters.containsKey(name)) return false

        // elimina
        _semesters.remove(name)

        // si borraste el activo, cambia a otro o crea uno por defecto
        if (currentSemester == name) {
            currentSemester = _semesters.keys.firstOrNull() ?: run {
                ensureSemester(DEFAULT_SEMESTER)
                DEFAULT_SEMESTER
            }
        }
        persistSnapshot()
        return true
    }

    fun renameSemester(old: String, new: String): Boolean {
        val trimmed = new.trim()
        if (trimmed.isEmpty()) return false
        if (!_semesters.containsKey(old)) return false
        if (old == trimmed) return true
        if (_semesters.containsKey(trimmed)) return false

        val list = _semesters.remove(old) ?: return false
        _semesters[trimmed] = list
        if (currentSemester == old) currentSemester = trimmed
        persistSnapshot()
        return true
    }

    private fun persistSnapshot() {
        val snapshot = snapshotState()
        viewModelScope.launch { repo.save(snapshot) }
    }

    private fun snapshotState(): ScheduleState {
        if (_semesters.isEmpty()) {
            ensureSemester(DEFAULT_SEMESTER)
        }
        val mapCopy = _semesters.mapValues { (_, list) -> list.toList() }
        val current = if (mapCopy.containsKey(currentSemester)) {
            currentSemester
        } else {
            mapCopy.keys.firstOrNull() ?: DEFAULT_SEMESTER
        }
        return ScheduleState(
            currentSemester = current,
            semesters = mapCopy
        )
    }

}

data class ScheduleState(
    val currentSemester: String,
    val semesters: Map<String, List<Course>>
)

class ScheduleViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ScheduleViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ScheduleViewModel(ScheduleRepository(context.applicationContext)) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

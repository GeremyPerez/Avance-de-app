package com.example.focusaula

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

private const val SCHEDULE_PREFS = "schedule_prefs"
private const val KEY_SCHEDULE_STATE = "schedule_state_v1"

class ScheduleRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        SCHEDULE_PREFS,
        Context.MODE_PRIVATE
    )

    suspend fun load(): ScheduleState? = withContext(Dispatchers.IO) {
        val raw = prefs.getString(KEY_SCHEDULE_STATE, null) ?: return@withContext null
        return@withContext runCatching { decode(raw) }.getOrNull()
    }

    suspend fun save(state: ScheduleState) = withContext(Dispatchers.IO) {
        prefs.edit().putString(KEY_SCHEDULE_STATE, encode(state)).apply()
    }

    private fun encode(state: ScheduleState): String {
        val obj = JSONObject()
        obj.put("currentSemester", state.currentSemester)
        val semestersObj = JSONObject()
        state.semesters.forEach { (name, courses) ->
            val array = JSONArray()
            courses.forEach { course ->
                array.put(
                    JSONObject().apply {
                        put("id", course.id)
                        put("name", course.name)
                        put("day", course.day.name)
                        put("startHour", course.startHour)
                        put("startMinute", course.startMinute)
                        put("endHour", course.endHour)
                        put("endMinute", course.endMinute)
                        put("room", course.room)
                        put("colorHex", course.colorHex)
                    }
                )
            }
            semestersObj.put(name, array)
        }
        obj.put("semesters", semestersObj)
        return obj.toString()
    }

    private fun decode(raw: String): ScheduleState {
        val obj = JSONObject(raw)
        val semestersObj = obj.optJSONObject("semesters") ?: JSONObject()
        val map = mutableMapOf<String, List<Course>>()
        val keys = semestersObj.keys()
        while (keys.hasNext()) {
            val name = keys.next()
            val array = semestersObj.optJSONArray(name) ?: JSONArray()
            val courses = mutableListOf<Course>()
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val storedId = if (item.has("id")) item.optLong("id") else null
                val dayName = item.optString("day", WeekDay.LUNES.name)
                val weekDay = runCatching { WeekDay.valueOf(dayName) }.getOrElse { WeekDay.LUNES }
                courses += Course(
                    id = storedId ?: Random.nextLong(),
                    name = item.optString("name"),
                    day = weekDay,
                    startHour = item.optInt("startHour"),
                    startMinute = item.optInt("startMinute"),
                    endHour = item.optInt("endHour"),
                    endMinute = item.optInt("endMinute"),
                    room = item.optString("room", ""),
                    colorHex = item.optString("colorHex", DEFAULT_COURSE_COLOR)
                )
            }
            map[name] = courses
        }
        val current = obj.optString("currentSemester", DEFAULT_SEMESTER)
        return ScheduleState(
            currentSemester = current,
            semesters = map
        )
    }
}

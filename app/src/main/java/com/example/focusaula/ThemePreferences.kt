package com.example.focusaula

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "user_prefs")

enum class ThemeMode(val label: String) {
    LIGHT("Claro"),
    DARK("Oscuro"),
    PASTEL("Pastel");

    companion object {
        fun fromValue(value: String?): ThemeMode =
            runCatching { value?.let { ThemeMode.valueOf(it) } }.getOrNull() ?: LIGHT
    }
}

class ThemeRepository(private val context: Context) {
    private val KEY_DARK = booleanPreferencesKey("dark_theme") // legacy boolean
    private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs: Preferences ->
        val stored = prefs[KEY_THEME_MODE]
        if (stored != null) {
            ThemeMode.fromValue(stored)
        } else {
            if (prefs.contains(KEY_DARK)) {
                if (prefs[KEY_DARK] == true) ThemeMode.DARK else ThemeMode.LIGHT
            } else ThemeMode.LIGHT
        }
    }

    suspend fun setTheme(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.name
            prefs.remove(KEY_DARK) // clear legacy flag
        }
    }
}

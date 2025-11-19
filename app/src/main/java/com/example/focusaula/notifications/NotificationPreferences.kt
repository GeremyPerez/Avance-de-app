package com.example.focusaula.notifications

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.notificationDataStore by preferencesDataStore(name = "notification_prefs")

data class NotificationSettings(
    val enabled: Boolean = false,
    val leadMinutes: Int = 30,
    val daysBefore: Int = 0
)

class NotificationPreferences(private val context: Context) {
    private val KEY_ENABLED = booleanPreferencesKey("notifications_enabled")
    private val KEY_LEAD_MINUTES = intPreferencesKey("notifications_lead_minutes")
    private val KEY_DAYS_BEFORE = intPreferencesKey("notifications_days_before")

    val settings: Flow<NotificationSettings> = context.notificationDataStore.data.map { prefs: Preferences ->
        NotificationSettings(
            enabled = prefs[KEY_ENABLED] ?: false,
            leadMinutes = prefs[KEY_LEAD_MINUTES] ?: 30,
            daysBefore = prefs[KEY_DAYS_BEFORE] ?: 0
        )
    }

    suspend fun setEnabled(enabled: Boolean) {
        context.notificationDataStore.edit { prefs ->
            prefs[KEY_ENABLED] = enabled
        }
    }

    suspend fun setLeadMinutes(minutes: Int) {
        context.notificationDataStore.edit { prefs ->
            prefs[KEY_LEAD_MINUTES] = minutes
        }
    }

    suspend fun setDaysBefore(days: Int) {
        val clamped = days.coerceIn(0, 30)
        context.notificationDataStore.edit { prefs ->
            prefs[KEY_DAYS_BEFORE] = clamped
        }
    }

    suspend fun current(): NotificationSettings = settings.first()
}

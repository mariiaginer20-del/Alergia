package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.reminderDataStore: DataStore<Preferences> by preferencesDataStore(name = "alerdia_reminder_prefs")

data class ReminderSettings(
    val enabled: Boolean = true,
    val hour: Int = 20,
    val minute: Int = 0
)

class ReminderPreferences(private val context: Context) {

    private object Keys {
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
    }

    val settingsFlow: Flow<ReminderSettings> = context.reminderDataStore.data.map { prefs ->
        ReminderSettings(
            enabled = prefs[Keys.REMINDER_ENABLED] ?: true,
            hour = (prefs[Keys.REMINDER_HOUR] ?: 20).coerceIn(0, 23),
            minute = (prefs[Keys.REMINDER_MINUTE] ?: 0).coerceIn(0, 59)
        )
    }

    suspend fun getSettings(): ReminderSettings = settingsFlow.first()

    suspend fun saveSettings(enabled: Boolean, hour: Int, minute: Int) {
        context.reminderDataStore.edit { prefs ->
            prefs[Keys.REMINDER_ENABLED] = enabled
            prefs[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            prefs[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }
}

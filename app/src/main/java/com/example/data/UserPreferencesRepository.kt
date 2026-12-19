package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.daymarkDataStore: DataStore<Preferences> by preferencesDataStore(name = "daymark_settings")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val notificationsEnabled: Boolean = true,
    val defaultReminderMinutes: Int = ReminderLeadTime.FIFTEEN_MIN.minutes,
    val selectedLanguage: AppLanguage? = null
)

class UserPreferencesRepository(private val context: Context) {
    private val dataStore = context.applicationContext.daymarkDataStore

    val preferences: Flow<UserPreferences> = dataStore.data.map { prefs ->
        UserPreferences(
            themeMode = ThemeMode.fromName(prefs[KEY_THEME_MODE]),
            notificationsEnabled = prefs[KEY_NOTIFICATIONS_ENABLED] ?: true,
            defaultReminderMinutes = prefs[KEY_DEFAULT_REMINDER_MINUTES]
                ?: ReminderLeadTime.FIFTEEN_MIN.minutes,
            selectedLanguage = AppLanguage.fromTag(prefs[KEY_LANGUAGE_CODE])
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.name
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_NOTIFICATIONS_ENABLED] = enabled
        }
    }

    suspend fun setDefaultReminderMinutes(minutes: Int) {
        dataStore.edit { prefs ->
            prefs[KEY_DEFAULT_REMINDER_MINUTES] = minutes
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        dataStore.edit { prefs ->
            prefs[KEY_LANGUAGE_CODE] = language.tag
        }
    }

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val KEY_DEFAULT_REMINDER_MINUTES = intPreferencesKey("default_reminder_minutes")
        val KEY_LANGUAGE_CODE = stringPreferencesKey("language_code")
    }
}

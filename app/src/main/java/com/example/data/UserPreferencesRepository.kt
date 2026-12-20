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
    val selectedLanguage: AppLanguage? = null,
    val advancedNotificationsUnlocked: Boolean = false,
    val normalSoundId: String = NotificationSoundOption.SOFT_CHIME.id,
    val highSoundId: String = NotificationSoundOption.CRYSTAL_BELL.id,
    val urgentSoundId: String = NotificationSoundOption.URGENT_ALERT.id,
    val vibrationPatternId: String = VibrationPattern.STANDARD.id
) {
    fun toNotificationCustomization(): NotificationCustomization = NotificationCustomization(
        isUnlocked = advancedNotificationsUnlocked,
        normalSound = NotificationSoundOption.fromId(normalSoundId),
        highSound = NotificationSoundOption.fromId(highSoundId),
        urgentSound = NotificationSoundOption.fromId(urgentSoundId),
        vibrationPattern = VibrationPattern.fromId(vibrationPatternId)
    )
}

class UserPreferencesRepository(private val context: Context) {
    private val dataStore = context.applicationContext.daymarkDataStore

    val preferences: Flow<UserPreferences> = dataStore.data.map { prefs ->
        UserPreferences(
            themeMode = ThemeMode.fromName(prefs[KEY_THEME_MODE]),
            notificationsEnabled = prefs[KEY_NOTIFICATIONS_ENABLED] ?: true,
            defaultReminderMinutes = prefs[KEY_DEFAULT_REMINDER_MINUTES]
                ?: ReminderLeadTime.FIFTEEN_MIN.minutes,
            selectedLanguage = AppLanguage.fromTag(prefs[KEY_LANGUAGE_CODE]),
            advancedNotificationsUnlocked = prefs[KEY_ADVANCED_NOTIFICATIONS_UNLOCKED] ?: false,
            normalSoundId = prefs[KEY_NORMAL_SOUND_ID] ?: NotificationSoundOption.SOFT_CHIME.id,
            highSoundId = prefs[KEY_HIGH_SOUND_ID] ?: NotificationSoundOption.CRYSTAL_BELL.id,
            urgentSoundId = prefs[KEY_URGENT_SOUND_ID] ?: NotificationSoundOption.URGENT_ALERT.id,
            vibrationPatternId = prefs[KEY_VIBRATION_PATTERN_ID] ?: VibrationPattern.STANDARD.id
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

    suspend fun setAdvancedNotificationsUnlocked(unlocked: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_ADVANCED_NOTIFICATIONS_UNLOCKED] = unlocked
        }
    }

    suspend fun setTierSound(tier: NotificationTier, sound: NotificationSoundOption) {
        val key = when (tier) {
            NotificationTier.NORMAL -> KEY_NORMAL_SOUND_ID
            NotificationTier.HIGH -> KEY_HIGH_SOUND_ID
            NotificationTier.URGENT -> KEY_URGENT_SOUND_ID
        }
        dataStore.edit { prefs ->
            prefs[key] = sound.id
        }
    }

    suspend fun setVibrationPattern(pattern: VibrationPattern) {
        dataStore.edit { prefs ->
            prefs[KEY_VIBRATION_PATTERN_ID] = pattern.id
        }
    }

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val KEY_DEFAULT_REMINDER_MINUTES = intPreferencesKey("default_reminder_minutes")
        val KEY_LANGUAGE_CODE = stringPreferencesKey("language_code")
        val KEY_ADVANCED_NOTIFICATIONS_UNLOCKED =
            booleanPreferencesKey("advanced_notifications_unlocked")
        val KEY_NORMAL_SOUND_ID = stringPreferencesKey("normal_sound_id")
        val KEY_HIGH_SOUND_ID = stringPreferencesKey("high_sound_id")
        val KEY_URGENT_SOUND_ID = stringPreferencesKey("urgent_sound_id")
        val KEY_VIBRATION_PATTERN_ID = stringPreferencesKey("vibration_pattern_id")
    }
}

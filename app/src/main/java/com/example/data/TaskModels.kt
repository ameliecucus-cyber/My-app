package com.example.data

import androidx.annotation.RawRes
import androidx.annotation.StringRes
import com.example.R

enum class AppLanguage(val tag: String, val nativeName: String) {
    ENGLISH("en", "English"),
    FRENCH("fr", "Français");

    companion object {
        fun fromTag(tag: String?): AppLanguage? =
            entries.firstOrNull { it.tag.equals(tag, ignoreCase = true) }
    }
}

enum class TaskPriority(val label: String, @StringRes val labelRes: Int, val sortRank: Int) {
    HIGH("High", R.string.priority_high, 0),
    MEDIUM("Medium", R.string.priority_medium, 1),
    LOW("Low", R.string.priority_low, 2)
}

enum class NotificationTier(@StringRes val labelRes: Int, val channelKey: String) {
    NORMAL(R.string.tier_normal, "normal"),
    HIGH(R.string.tier_high, "high"),
    URGENT(R.string.tier_urgent, "urgent")
}

fun TaskPriority.toNotificationTier(): NotificationTier = when (this) {
    TaskPriority.LOW -> NotificationTier.NORMAL
    TaskPriority.MEDIUM -> NotificationTier.HIGH
    TaskPriority.HIGH -> NotificationTier.URGENT
}

enum class NotificationSoundOption(
    val id: String,
    @StringRes val labelRes: Int,
    @RawRes val rawResId: Int?
) {
    SYSTEM_DEFAULT("system", R.string.sound_system_default, null),
    SOFT_CHIME("soft_chime", R.string.sound_soft_chime, R.raw.sound_soft_chime),
    CRYSTAL_BELL("crystal_bell", R.string.sound_crystal_bell, R.raw.sound_crystal_bell),
    PULSE_PING("pulse_ping", R.string.sound_pulse_ping, R.raw.sound_pulse_ping),
    URGENT_ALERT("urgent_alert", R.string.sound_urgent_alert, R.raw.sound_urgent_alert),
    SILENT("silent", R.string.sound_silent, null);

    companion object {
        fun fromId(id: String?): NotificationSoundOption =
            entries.firstOrNull { it.id == id } ?: SYSTEM_DEFAULT
    }
}

enum class VibrationPattern(
    val id: String,
    @StringRes val labelRes: Int,
    val timings: LongArray
) {
    STANDARD("standard", R.string.vibration_standard, longArrayOf(0, 220)),
    GENTLE("gentle", R.string.vibration_gentle, longArrayOf(0, 90)),
    DOUBLE("double", R.string.vibration_double, longArrayOf(0, 120, 90, 120)),
    STRONG("strong", R.string.vibration_strong, longArrayOf(0, 280, 100, 280)),
    OFF("off", R.string.vibration_off, LongArray(0));

    companion object {
        fun fromId(id: String?): VibrationPattern =
            entries.firstOrNull { it.id == id } ?: STANDARD
    }
}

data class NotificationCustomization(
    val isUnlocked: Boolean = false,
    val normalSound: NotificationSoundOption = NotificationSoundOption.SOFT_CHIME,
    val highSound: NotificationSoundOption = NotificationSoundOption.CRYSTAL_BELL,
    val urgentSound: NotificationSoundOption = NotificationSoundOption.URGENT_ALERT,
    val vibrationPattern: VibrationPattern = VibrationPattern.STANDARD
) {
    fun soundFor(tier: NotificationTier): NotificationSoundOption = when (tier) {
        NotificationTier.NORMAL -> normalSound
        NotificationTier.HIGH -> highSound
        NotificationTier.URGENT -> urgentSound
    }
}

enum class TaskCategory(val label: String, @StringRes val labelRes: Int) {
    WORK("Work", R.string.category_work),
    PERSONAL("Personal", R.string.category_personal),
    HEALTH("Health", R.string.category_health),
    ERRANDS("Errands", R.string.category_errands),
    OTHER("General", R.string.category_other)
}

enum class ReminderLeadTime(val minutes: Int, val label: String, @StringRes val labelRes: Int) {
    NONE(-1, "Off", R.string.reminder_off),
    AT_DEADLINE(0, "At deadline", R.string.reminder_at_deadline),
    FIFTEEN_MIN(15, "15 min early", R.string.reminder_15m),
    THIRTY_MIN(30, "30 min early", R.string.reminder_30m),
    ONE_HOUR(60, "1 hour early", R.string.reminder_1h);

    companion object {
        fun fromMinutes(minutes: Int): ReminderLeadTime =
            entries.firstOrNull { it.minutes == minutes } ?: FIFTEEN_MIN
    }
}

enum class ThemeMode(val label: String, @StringRes val labelRes: Int) {
    SYSTEM("System", R.string.theme_system),
    LIGHT("Light", R.string.theme_light),
    DARK("Dark", R.string.theme_dark);

    companion object {
        fun fromName(name: String?): ThemeMode =
            entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

enum class TaskFilter(val label: String, @StringRes val labelRes: Int) {
    ALL("All", R.string.filter_all),
    TODAY("Today", R.string.filter_today),
    UPCOMING("Upcoming", R.string.filter_upcoming),
    PRIORITY("High Priority", R.string.filter_priority),
    COMPLETED("Done", R.string.filter_completed)
}

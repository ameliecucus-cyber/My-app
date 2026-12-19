package com.example.data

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

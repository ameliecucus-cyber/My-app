package com.example.data

enum class TaskPriority(val label: String, val sortRank: Int) {
    HIGH("High", 0),
    MEDIUM("Medium", 1),
    LOW("Low", 2)
}

enum class TaskCategory(val label: String) {
    WORK("Work"),
    PERSONAL("Personal"),
    HEALTH("Health"),
    ERRANDS("Errands"),
    OTHER("General")
}

enum class ReminderLeadTime(val minutes: Int, val label: String) {
    NONE(-1, "Off"),
    AT_DEADLINE(0, "At deadline"),
    FIFTEEN_MIN(15, "15 min early"),
    THIRTY_MIN(30, "30 min early"),
    ONE_HOUR(60, "1 hour early");

    companion object {
        fun fromMinutes(minutes: Int): ReminderLeadTime =
            entries.firstOrNull { it.minutes == minutes } ?: FIFTEEN_MIN
    }
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromName(name: String?): ThemeMode =
            entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

enum class TaskFilter(val label: String) {
    ALL("All"),
    TODAY("Today"),
    UPCOMING("Upcoming"),
    PRIORITY("High Priority"),
    COMPLETED("Done")
}

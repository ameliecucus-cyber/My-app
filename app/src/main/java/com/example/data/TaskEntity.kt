package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val notes: String = "",
    val dueAtMillis: Long? = null,
    val reminderMinutesBefore: Int = ReminderLeadTime.FIFTEEN_MIN.minutes,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val category: TaskCategory = TaskCategory.PERSONAL,
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun reminderTriggerAtMillis(): Long? {
        val due = dueAtMillis ?: return null
        if (reminderMinutesBefore < 0 || isCompleted) return null
        return due - reminderMinutesBefore * 60_000L
    }
}

class TaskConverters {
    @TypeConverter
    fun fromPriority(priority: TaskPriority): String = priority.name

    @TypeConverter
    fun toPriority(value: String?): TaskPriority =
        TaskPriority.entries.firstOrNull { it.name == value } ?: TaskPriority.MEDIUM

    @TypeConverter
    fun fromCategory(category: TaskCategory): String = category.name

    @TypeConverter
    fun toCategory(value: String?): TaskCategory =
        TaskCategory.entries.firstOrNull { it.name == value } ?: TaskCategory.PERSONAL
}

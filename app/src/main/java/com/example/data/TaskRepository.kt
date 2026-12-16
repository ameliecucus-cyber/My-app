package com.example.data

import com.example.notifications.DeadlineScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class TaskRepository(
    private val taskDao: TaskDao,
    private val scheduler: DeadlineScheduler,
    private val preferencesRepository: UserPreferencesRepository
) {
    val allTasks: Flow<List<TaskEntity>> = taskDao.observeAllTasks()

    suspend fun createTask(task: TaskEntity): Long {
        val newId = taskDao.insertTask(task)
        val savedTask = task.copy(id = newId)
        val prefs = preferencesRepository.preferences.first()
        scheduler.scheduleForTask(savedTask, prefs.notificationsEnabled)
        return newId
    }

    suspend fun updateTask(task: TaskEntity) {
        taskDao.updateTask(task)
        val prefs = preferencesRepository.preferences.first()
        scheduler.scheduleForTask(task, prefs.notificationsEnabled)
    }

    suspend fun toggleCompleted(task: TaskEntity) {
        val newCompleted = !task.isCompleted
        val completedAt = if (newCompleted) System.currentTimeMillis() else null
        taskDao.setTaskCompleted(task.id, newCompleted, completedAt)
        val updated = task.copy(isCompleted = newCompleted, completedAtMillis = completedAt)
        val prefs = preferencesRepository.preferences.first()
        if (newCompleted) {
            scheduler.cancelForTask(task.id)
        } else {
            scheduler.scheduleForTask(updated, prefs.notificationsEnabled)
        }
    }

    suspend fun deleteTask(task: TaskEntity) {
        taskDao.deleteTaskById(task.id)
        scheduler.cancelForTask(task.id)
    }

    suspend fun restoreTask(task: TaskEntity) {
        val id = taskDao.insertTask(task)
        val restored = task.copy(id = id)
        val prefs = preferencesRepository.preferences.first()
        scheduler.scheduleForTask(restored, prefs.notificationsEnabled)
    }

    suspend fun clearCompleted() {
        taskDao.deleteCompletedTasks()
    }

    suspend fun syncAllReminders(notificationsEnabled: Boolean) {
        val tasks = taskDao.getActiveTasksWithReminders()
        scheduler.rescheduleAll(tasks, notificationsEnabled)
    }
}

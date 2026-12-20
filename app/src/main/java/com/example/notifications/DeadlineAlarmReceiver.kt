package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.DaymarkDatabase
import com.example.data.ReminderLeadTime
import com.example.data.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class DeadlineAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
        if (taskId <= 0L) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = DaymarkDatabase.getInstance(appContext)
                val dao = db.taskDao()
                val prefs = UserPreferencesRepository(appContext).preferences.first()
                val scheduler = DeadlineScheduler(appContext)

                when (intent.action) {
                    ACTION_DEADLINE_ALERT -> {
                        val task = dao.getTaskById(taskId)
                        if (task != null && !task.isCompleted && prefs.notificationsEnabled) {
                            NotificationHelper.showDeadlineNotification(
                                appContext,
                                task,
                                prefs.selectedLanguage,
                                prefs.toNotificationCustomization()
                            )
                        }
                    }

                    ACTION_MARK_DONE -> {
                        dao.setTaskCompleted(
                            id = taskId,
                            completed = true,
                            completedAtMillis = System.currentTimeMillis()
                        )
                        scheduler.cancelForTask(taskId)
                    }

                    ACTION_SNOOZE_15M -> {
                        val snoozeDue = System.currentTimeMillis() + 15 * 60_000L
                        dao.updateTaskDeadline(
                            id = taskId,
                            dueAtMillis = snoozeDue,
                            reminderMinutesBefore = ReminderLeadTime.AT_DEADLINE.minutes
                        )
                        NotificationHelper.cancelNotification(appContext, taskId)
                        val updatedTask = dao.getTaskById(taskId)
                        if (updatedTask != null) {
                            scheduler.scheduleForTask(updatedTask, prefs.notificationsEnabled)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_DEADLINE_ALERT = "com.example.ACTION_DEADLINE_ALERT"
        const val ACTION_MARK_DONE = "com.example.ACTION_MARK_DONE"
        const val ACTION_SNOOZE_15M = "com.example.ACTION_SNOOZE_15M"
    }
}

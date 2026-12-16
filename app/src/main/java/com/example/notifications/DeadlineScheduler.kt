package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.AlarmManagerCompat
import com.example.data.TaskEntity

class DeadlineScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleForTask(task: TaskEntity, notificationsEnabled: Boolean) {
        cancelForTask(task.id)
        if (!notificationsEnabled || task.isCompleted) return

        val rawTriggerAt = task.reminderTriggerAtMillis() ?: return
        val dueAt = task.dueAtMillis ?: return
        val now = System.currentTimeMillis()

        // If the lead-time trigger already passed recently while the deadline is still active/recent,
        // deliver promptly within 3 seconds; skip tasks far in the past.
        val triggerAt = when {
            rawTriggerAt > now -> rawTriggerAt
            dueAt >= now - 60_000L -> now + 3_000L
            else -> return
        }

        val pendingIntent = buildAlarmPendingIntent(task.id)
        AlarmManagerCompat.setAndAllowWhileIdle(
            alarmManager,
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            pendingIntent
        )
    }

    fun cancelForTask(taskId: Long) {
        val pendingIntent = buildAlarmPendingIntent(taskId)
        alarmManager.cancel(pendingIntent)
        NotificationHelper.cancelNotification(appContext, taskId)
    }

    fun rescheduleAll(tasks: List<TaskEntity>, notificationsEnabled: Boolean) {
        tasks.forEach { task ->
            if (notificationsEnabled && !task.isCompleted) {
                scheduleForTask(task, notificationsEnabled = true)
            } else {
                cancelForTask(task.id)
            }
        }
    }

    private fun buildAlarmPendingIntent(taskId: Long): PendingIntent {
        val intent = Intent(appContext, DeadlineAlarmReceiver::class.java).apply {
            action = DeadlineAlarmReceiver.ACTION_DEADLINE_ALERT
            putExtra(NotificationHelper.EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getBroadcast(
            appContext,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

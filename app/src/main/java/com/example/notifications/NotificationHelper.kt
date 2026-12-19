package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppLanguage
import com.example.data.TaskEntity
import com.example.ui.LocaleHelper
import com.example.ui.components.DeadlineFormatter

object NotificationHelper {
    const val CHANNEL_ID = "daymark_deadlines"
    const val EXTRA_TASK_ID = "extra_task_id"
    const val TEST_NOTIFICATION_ID = 999999

    fun ensureChannel(context: Context, language: AppLanguage? = null) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val localized = if (language != null) LocaleHelper.wrapContext(context, language) else context
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                localized.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = localized.getString(R.string.notification_channel_desc)
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun showDeadlineNotification(
        context: Context,
        task: TaskEntity,
        language: AppLanguage? = null
    ) {
        if (!hasNotificationPermission(context)) return
        val localized = if (language != null) LocaleHelper.wrapContext(context, language) else context
        ensureChannel(context, language)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TASK_ID, task.id)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            task.id.toInt(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val markDoneIntent = Intent(context, DeadlineAlarmReceiver::class.java).apply {
            action = DeadlineAlarmReceiver.ACTION_MARK_DONE
            putExtra(EXTRA_TASK_ID, task.id)
        }
        val markDonePendingIntent = PendingIntent.getBroadcast(
            context,
            ("done_" + task.id).hashCode(),
            markDoneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, DeadlineAlarmReceiver::class.java).apply {
            action = DeadlineAlarmReceiver.ACTION_SNOOZE_15M
            putExtra(EXTRA_TASK_ID, task.id)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            ("snooze_" + task.id).hashCode(),
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dueText = task.dueAtMillis?.let { due ->
            DeadlineFormatter.formatTimeOnly(due, language)
        } ?: localized.getString(R.string.notif_due_now_word)

        val titlePrefix = if (task.reminderMinutesBefore > 0) {
            localized.getString(R.string.notif_upcoming_prefix)
        } else {
            localized.getString(R.string.notif_due_now_prefix)
        }

        val summaryLine = localized.getString(
            R.string.notif_body_format,
            localized.getString(task.category.labelRes),
            localized.getString(task.priority.labelRes),
            dueText
        )
        val bodyText = buildString {
            append(summaryLine)
            if (task.notes.isNotBlank()) {
                append("\n")
                append(task.notes.trim())
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_mark)
            .setContentTitle("$titlePrefix: ${task.title}")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .addAction(0, localized.getString(R.string.action_mark_done), markDonePendingIntent)
            .addAction(0, localized.getString(R.string.action_snooze_15m), snoozePendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(task.id.toInt(), notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }

    fun showSampleTestNotification(context: Context, language: AppLanguage? = null) {
        if (!hasNotificationPermission(context)) return
        val localized = if (language != null) LocaleHelper.wrapContext(context, language) else context
        ensureChannel(context, language)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            TEST_NOTIFICATION_ID,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_mark)
            .setContentTitle(localized.getString(R.string.notif_test_title))
            .setContentText(localized.getString(R.string.notif_test_body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(TEST_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }

    fun cancelNotification(context: Context, taskId: Long) {
        NotificationManagerCompat.from(context).cancel(taskId.toInt())
    }
}

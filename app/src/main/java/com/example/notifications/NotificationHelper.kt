package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppLanguage
import com.example.data.NotificationCustomization
import com.example.data.NotificationSoundOption
import com.example.data.NotificationTier
import com.example.data.TaskEntity
import com.example.data.VibrationPattern
import com.example.data.toNotificationTier
import com.example.ui.LocaleHelper
import com.example.ui.components.DeadlineFormatter

object NotificationHelper {
    const val CHANNEL_ID = "daymark_deadlines"
    const val EXTRA_TASK_ID = "extra_task_id"
    const val TEST_NOTIFICATION_ID = 999999
    const val TIER_PREVIEW_NOTIFICATION_ID = 999998

    fun channelIdFor(
        tier: NotificationTier,
        sound: NotificationSoundOption,
        vibration: VibrationPattern
    ): String = "daymark_adv_${tier.channelKey}_${sound.id}_${vibration.id}"

    fun resolveSoundUri(context: Context, sound: NotificationSoundOption): Uri? = when {
        sound == NotificationSoundOption.SILENT -> null
        sound.rawResId != null -> Uri.parse(
            "android.resource://${context.packageName}/${sound.rawResId}"
        )
        else -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    }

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

    fun ensureCustomChannel(
        context: Context,
        tier: NotificationTier,
        sound: NotificationSoundOption,
        vibration: VibrationPattern,
        language: AppLanguage? = null
    ): String {
        val id = channelIdFor(tier, sound, vibration)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val localized = if (language != null) LocaleHelper.wrapContext(context, language) else context
            val manager = context.getSystemService(NotificationManager::class.java) ?: return CHANNEL_ID
            val importance = when (tier) {
                NotificationTier.NORMAL -> NotificationManager.IMPORTANCE_DEFAULT
                NotificationTier.HIGH,
                NotificationTier.URGENT -> NotificationManager.IMPORTANCE_HIGH
            }
            val channelName = localized.getString(
                R.string.notif_custom_channel_name,
                localized.getString(tier.labelRes)
            )
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val channel = NotificationChannel(id, channelName, importance).apply {
                description = localized.getString(
                    R.string.notif_custom_channel_desc,
                    localized.getString(sound.labelRes),
                    localized.getString(vibration.labelRes)
                )
                setSound(resolveSoundUri(context, sound), audioAttributes)
                if (vibration == VibrationPattern.OFF || vibration.timings.isEmpty()) {
                    enableVibration(false)
                } else {
                    enableVibration(true)
                    vibrationPattern = vibration.timings
                }
            }
            manager.createNotificationChannel(channel)
        }
        return id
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
        language: AppLanguage? = null,
        customization: NotificationCustomization? = null
    ) {
        if (!hasNotificationPermission(context)) return
        val localized = if (language != null) LocaleHelper.wrapContext(context, language) else context
        val useCustom = customization?.isUnlocked == true
        val tier = task.priority.toNotificationTier()
        val selectedSound = if (useCustom) customization.soundFor(tier) else null
        val selectedVibration = if (useCustom) customization.vibrationPattern else null

        val targetChannelId = if (useCustom && selectedSound != null && selectedVibration != null) {
            ensureCustomChannel(context, tier, selectedSound, selectedVibration, language)
        } else {
            ensureChannel(context, language)
            CHANNEL_ID
        }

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

        val compatPriority = when (tier) {
            NotificationTier.NORMAL -> NotificationCompat.PRIORITY_DEFAULT
            NotificationTier.HIGH -> NotificationCompat.PRIORITY_HIGH
            NotificationTier.URGENT -> NotificationCompat.PRIORITY_MAX
        }

        val builder = NotificationCompat.Builder(context, targetChannelId)
            .setSmallIcon(R.drawable.ic_notification_mark)
            .setContentTitle("$titlePrefix: ${task.title}")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(if (useCustom) compatPriority else NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .addAction(0, localized.getString(R.string.action_mark_done), markDonePendingIntent)
            .addAction(0, localized.getString(R.string.action_snooze_15m), snoozePendingIntent)

        // Pre-Oreo fallback applies sound and vibration directly on the notification builder.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O && useCustom && selectedSound != null && selectedVibration != null) {
            builder.setSound(resolveSoundUri(context, selectedSound))
            if (selectedVibration == VibrationPattern.OFF || selectedVibration.timings.isEmpty()) {
                builder.setVibrate(longArrayOf(0L))
            } else {
                builder.setVibrate(selectedVibration.timings)
            }
        }

        try {
            NotificationManagerCompat.from(context).notify(task.id.toInt(), builder.build())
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

    fun showTierPreviewNotification(
        context: Context,
        tier: NotificationTier,
        customization: NotificationCustomization,
        language: AppLanguage? = null
    ) {
        if (!hasNotificationPermission(context)) return
        val localized = if (language != null) LocaleHelper.wrapContext(context, language) else context
        val sound = customization.soundFor(tier)
        val vibration = customization.vibrationPattern
        val targetChannelId = ensureCustomChannel(context, tier, sound, vibration, language)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            TIER_PREVIEW_NOTIFICATION_ID,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val compatPriority = when (tier) {
            NotificationTier.NORMAL -> NotificationCompat.PRIORITY_DEFAULT
            NotificationTier.HIGH -> NotificationCompat.PRIORITY_HIGH
            NotificationTier.URGENT -> NotificationCompat.PRIORITY_MAX
        }

        val builder = NotificationCompat.Builder(context, targetChannelId)
            .setSmallIcon(R.drawable.ic_notification_mark)
            .setContentTitle(
                localized.getString(
                    R.string.notif_tier_test_title,
                    localized.getString(tier.labelRes)
                )
            )
            .setContentText(
                localized.getString(
                    R.string.notif_tier_test_body,
                    localized.getString(sound.labelRes),
                    localized.getString(vibration.labelRes)
                )
            )
            .setPriority(compatPriority)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            builder.setSound(resolveSoundUri(context, sound))
            if (vibration == VibrationPattern.OFF || vibration.timings.isEmpty()) {
                builder.setVibrate(longArrayOf(0L))
            } else {
                builder.setVibrate(vibration.timings)
            }
        }

        try {
            NotificationManagerCompat.from(context).notify(
                TIER_PREVIEW_NOTIFICATION_ID,
                builder.build()
            )
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }

    fun cancelNotification(context: Context, taskId: Long) {
        NotificationManagerCompat.from(context).cancel(taskId.toInt())
    }
}

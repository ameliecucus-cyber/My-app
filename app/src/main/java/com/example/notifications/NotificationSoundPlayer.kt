package com.example.notifications

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.NotificationSoundOption
import com.example.data.VibrationPattern

class NotificationSoundPlayer {
    private var mediaPlayer: MediaPlayer? = null
    private var ringtone: Ringtone? = null

    fun previewSound(context: Context, option: NotificationSoundOption) {
        stop()
        if (option == NotificationSoundOption.SILENT) return

        val appContext = context.applicationContext
        try {
            val rawRes = option.rawResId
            if (rawRes != null) {
                val player = MediaPlayer.create(appContext, rawRes) ?: return
                player.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                player.setOnCompletionListener { completed ->
                    completed.release()
                    if (mediaPlayer === completed) {
                        mediaPlayer = null
                    }
                }
                mediaPlayer = player
                player.start()
            } else if (option == NotificationSoundOption.SYSTEM_DEFAULT) {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION) ?: return
                val tone = RingtoneManager.getRingtone(appContext, uri) ?: return
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    tone.audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                }
                ringtone = tone
                tone.play()
            }
        } catch (_: Exception) {
            stop()
        }
    }

    fun previewVibration(context: Context, pattern: VibrationPattern) {
        if (pattern == VibrationPattern.OFF || pattern.timings.isEmpty()) return

        val appContext = context.applicationContext
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = appContext.getSystemService(VibratorManager::class.java)
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (!vibrator.hasVibrator()) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern.timings, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern.timings, -1)
            }
        } catch (_: Exception) {
            // Device may lack vibration hardware or restrict haptics.
        }
    }

    fun stop() {
        try {
            mediaPlayer?.let { player ->
                if (player.isPlaying) player.stop()
                player.release()
            }
        } catch (_: Exception) {
            // Already released.
        } finally {
            mediaPlayer = null
        }

        try {
            ringtone?.stop()
        } catch (_: Exception) {
            // Already stopped.
        } finally {
            ringtone = null
        }
    }
}

package com.example.ui.components

import com.example.data.AppLanguage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class DeadlineUrgency {
    NONE,
    NORMAL,
    SOON,
    OVERDUE
}

data class DeadlineDisplay(
    val text: String,
    val urgency: DeadlineUrgency
)

object DeadlineFormatter {
    private fun timeFormat(locale: Locale): SimpleDateFormat =
        if (locale.language == "fr") {
            SimpleDateFormat("HH:mm", locale)
        } else {
            SimpleDateFormat("h:mm a", locale)
        }

    private fun weekdayTimeFormat(locale: Locale): SimpleDateFormat =
        if (locale.language == "fr") {
            SimpleDateFormat("EEE · HH:mm", locale)
        } else {
            SimpleDateFormat("EEE · h:mm a", locale)
        }

    private fun dateTimeFormat(locale: Locale): SimpleDateFormat =
        if (locale.language == "fr") {
            SimpleDateFormat("d MMM · HH:mm", locale)
        } else {
            SimpleDateFormat("MMM d · h:mm a", locale)
        }

    private fun headerDateFormat(locale: Locale): SimpleDateFormat =
        if (locale.language == "fr") {
            SimpleDateFormat("EEEE d MMM", locale)
        } else {
            SimpleDateFormat("EEEE, MMM d", locale)
        }

    fun formatHeaderDate(
        nowMillis: Long = System.currentTimeMillis(),
        language: AppLanguage? = null
    ): String {
        val locale = localeFor(language)
        return headerDateFormat(locale).format(Date(nowMillis))
    }

    fun formatDateTimeFull(
        millis: Long,
        language: AppLanguage? = null
    ): String {
        val locale = localeFor(language)
        return dateTimeFormat(locale).format(Date(millis))
    }

    fun formatTimeOnly(
        millis: Long,
        language: AppLanguage? = null
    ): String {
        val locale = localeFor(language)
        return timeFormat(locale).format(Date(millis))
    }

    fun formatDeadline(
        dueAtMillis: Long?,
        isCompleted: Boolean,
        nowMillis: Long = System.currentTimeMillis(),
        language: AppLanguage? = null
    ): DeadlineDisplay? {
        if (dueAtMillis == null) return null

        val locale = localeFor(language)
        val isFrench = locale.language == "fr"
        val diffMillis = dueAtMillis - nowMillis
        val diffMinutes = diffMillis / 60_000L

        if (isCompleted) {
            return DeadlineDisplay(
                text = formatDateLabel(dueAtMillis, nowMillis, locale),
                urgency = DeadlineUrgency.NONE
            )
        }

        if (diffMillis < 0) {
            val absMinutes = -diffMinutes
            val overdueText = if (isFrench) {
                when {
                    absMinutes < 60 -> "En retard ${absMinutes.coerceAtLeast(1)} min"
                    absMinutes < 24 * 60 -> "En retard ${absMinutes / 60} h"
                    else -> "En retard ${absMinutes / (24 * 60)} j"
                }
            } else {
                when {
                    absMinutes < 60 -> "Overdue ${absMinutes.coerceAtLeast(1)}m"
                    absMinutes < 24 * 60 -> "Overdue ${absMinutes / 60}h"
                    else -> "Overdue ${absMinutes / (24 * 60)}d"
                }
            }
            return DeadlineDisplay(overdueText, DeadlineUrgency.OVERDUE)
        }

        if (diffMinutes <= 120) {
            val soonText = if (isFrench) {
                when {
                    diffMinutes <= 1 -> "À rendre"
                    diffMinutes < 60 -> "Dans ${diffMinutes} min"
                    else -> "Dans ${diffMinutes / 60} h ${diffMinutes % 60} min"
                }
            } else {
                when {
                    diffMinutes <= 1 -> "Due now"
                    diffMinutes < 60 -> "In ${diffMinutes}m"
                    else -> "In ${diffMinutes / 60}h ${diffMinutes % 60}m"
                }
            }
            return DeadlineDisplay(soonText, DeadlineUrgency.SOON)
        }

        return DeadlineDisplay(
            text = formatDateLabel(dueAtMillis, nowMillis, locale),
            urgency = DeadlineUrgency.NORMAL
        )
    }

    private fun formatDateLabel(targetMillis: Long, nowMillis: Long, locale: Locale): String {
        val isFrench = locale.language == "fr"
        val targetCal = Calendar.getInstance().apply { timeInMillis = targetMillis }
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }

        val sameDay = targetCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
            targetCal.get(Calendar.DAY_OF_YEAR) == nowCal.get(Calendar.DAY_OF_YEAR)

        val tomorrowCal = (nowCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val isTomorrow = targetCal.get(Calendar.YEAR) == tomorrowCal.get(Calendar.YEAR) &&
            targetCal.get(Calendar.DAY_OF_YEAR) == tomorrowCal.get(Calendar.DAY_OF_YEAR)

        val daysAway = ((targetMillis - nowMillis) / (24L * 60L * 60L * 1000L))
        val todayLabel = if (isFrench) "Aujourd'hui" else "Today"
        val tomorrowLabel = if (isFrench) "Demain" else "Tomorrow"

        return when {
            sameDay -> "$todayLabel · ${timeFormat(locale).format(Date(targetMillis))}"
            isTomorrow -> "$tomorrowLabel · ${timeFormat(locale).format(Date(targetMillis))}"
            daysAway in 0..6 -> weekdayTimeFormat(locale).format(Date(targetMillis))
            else -> dateTimeFormat(locale).format(Date(targetMillis))
        }
    }

    private fun localeFor(language: AppLanguage?): Locale =
        when (language) {
            AppLanguage.FRENCH -> Locale.FRENCH
            AppLanguage.ENGLISH -> Locale.ENGLISH
            null -> Locale.getDefault()
        }
}

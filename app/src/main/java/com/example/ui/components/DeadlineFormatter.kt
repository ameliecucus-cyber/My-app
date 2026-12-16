package com.example.ui.components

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
    private val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
    private val weekdayTimeFormat = SimpleDateFormat("EEE · h:mm a", Locale.getDefault())
    private val dateTimeFormat = SimpleDateFormat("MMM d · h:mm a", Locale.getDefault())
    private val headerDateFormat = SimpleDateFormat("EEEE, MMM d", Locale.getDefault())

    fun formatHeaderDate(nowMillis: Long = System.currentTimeMillis()): String =
        headerDateFormat.format(Date(nowMillis))

    fun formatDateTimeFull(millis: Long): String =
        dateTimeFormat.format(Date(millis))

    fun formatDeadline(
        dueAtMillis: Long?,
        isCompleted: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): DeadlineDisplay? {
        if (dueAtMillis == null) return null

        val diffMillis = dueAtMillis - nowMillis
        val diffMinutes = diffMillis / 60_000L

        if (isCompleted) {
            return DeadlineDisplay(
                text = formatDateLabel(dueAtMillis, nowMillis),
                urgency = DeadlineUrgency.NONE
            )
        }

        if (diffMillis < 0) {
            val absMinutes = -diffMinutes
            val overdueText = when {
                absMinutes < 60 -> "Overdue ${absMinutes.coerceAtLeast(1)}m"
                absMinutes < 24 * 60 -> "Overdue ${absMinutes / 60}h"
                else -> "Overdue ${absMinutes / (24 * 60)}d"
            }
            return DeadlineDisplay(overdueText, DeadlineUrgency.OVERDUE)
        }

        if (diffMinutes <= 120) {
            val soonText = when {
                diffMinutes <= 1 -> "Due now"
                diffMinutes < 60 -> "In ${diffMinutes}m"
                else -> "In ${diffMinutes / 60}h ${diffMinutes % 60}m"
            }
            return DeadlineDisplay(soonText, DeadlineUrgency.SOON)
        }

        return DeadlineDisplay(
            text = formatDateLabel(dueAtMillis, nowMillis),
            urgency = DeadlineUrgency.NORMAL
        )
    }

    private fun formatDateLabel(targetMillis: Long, nowMillis: Long): String {
        val targetCal = Calendar.getInstance().apply { timeInMillis = targetMillis }
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }

        val sameDay = targetCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
            targetCal.get(Calendar.DAY_OF_YEAR) == nowCal.get(Calendar.DAY_OF_YEAR)

        val tomorrowCal = (nowCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val isTomorrow = targetCal.get(Calendar.YEAR) == tomorrowCal.get(Calendar.YEAR) &&
            targetCal.get(Calendar.DAY_OF_YEAR) == tomorrowCal.get(Calendar.DAY_OF_YEAR)

        val daysAway = ((targetMillis - nowMillis) / (24L * 60L * 60L * 1000L))

        return when {
            sameDay -> "Today · ${timeFormat.format(Date(targetMillis))}"
            isTomorrow -> "Tomorrow · ${timeFormat.format(Date(targetMillis))}"
            daysAway in 0..6 -> weekdayTimeFormat.format(Date(targetMillis))
            else -> dateTimeFormat.format(Date(targetMillis))
        }
    }
}

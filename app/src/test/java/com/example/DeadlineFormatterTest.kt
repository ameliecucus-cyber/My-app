package com.example

import com.example.data.ReminderLeadTime
import com.example.data.TaskEntity
import com.example.ui.components.DeadlineFormatter
import com.example.ui.components.DeadlineUrgency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeadlineFormatterTest {

    @Test
    fun `reminder trigger subtracts lead time from deadline`() {
        val dueAt = 1_000_000_000L
        val task = TaskEntity(
            id = 1L,
            title = "Submit report",
            dueAtMillis = dueAt,
            reminderMinutesBefore = ReminderLeadTime.FIFTEEN_MIN.minutes
        )
        assertEquals(dueAt - 15 * 60_000L, task.reminderTriggerAtMillis())
    }

    @Test
    fun `completed or disabled task returns null reminder trigger`() {
        val dueAt = 1_000_000_000L
        val completed = TaskEntity(
            title = "Done",
            dueAtMillis = dueAt,
            isCompleted = true
        )
        val noAlert = TaskEntity(
            title = "Silent",
            dueAtMillis = dueAt,
            reminderMinutesBefore = ReminderLeadTime.NONE.minutes
        )
        assertNull(completed.reminderTriggerAtMillis())
        assertNull(noAlert.reminderTriggerAtMillis())
    }

    @Test
    fun `deadline formatter marks overdue and due soon states`() {
        val now = 2_000_000_000L
        val overdue = DeadlineFormatter.formatDeadline(
            dueAtMillis = now - 30 * 60_000L,
            isCompleted = false,
            nowMillis = now
        )
        val soon = DeadlineFormatter.formatDeadline(
            dueAtMillis = now + 45 * 60_000L,
            isCompleted = false,
            nowMillis = now
        )
        assertEquals(DeadlineUrgency.OVERDUE, overdue?.urgency)
        assertEquals(DeadlineUrgency.SOON, soon?.urgency)
    }
}

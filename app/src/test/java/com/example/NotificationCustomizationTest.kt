package com.example

import com.example.data.NotificationCustomization
import com.example.data.NotificationSoundOption
import com.example.data.NotificationTier
import com.example.data.TaskPriority
import com.example.data.UserPreferences
import com.example.data.VibrationPattern
import com.example.data.toNotificationTier
import com.example.notifications.NotificationHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationCustomizationTest {

    @Test
    fun taskPriorityMapsToExpectedNotificationTier() {
        assertEquals(NotificationTier.NORMAL, TaskPriority.LOW.toNotificationTier())
        assertEquals(NotificationTier.HIGH, TaskPriority.MEDIUM.toNotificationTier())
        assertEquals(NotificationTier.URGENT, TaskPriority.HIGH.toNotificationTier())
    }

    @Test
    fun soundOptionFromIdResolvesAndFallsBackToSystemDefault() {
        assertEquals(NotificationSoundOption.SOFT_CHIME, NotificationSoundOption.fromId("soft_chime"))
        assertEquals(NotificationSoundOption.CRYSTAL_BELL, NotificationSoundOption.fromId("crystal_bell"))
        assertEquals(NotificationSoundOption.PULSE_PING, NotificationSoundOption.fromId("pulse_ping"))
        assertEquals(NotificationSoundOption.URGENT_ALERT, NotificationSoundOption.fromId("urgent_alert"))
        assertEquals(NotificationSoundOption.SILENT, NotificationSoundOption.fromId("silent"))
        assertEquals(NotificationSoundOption.SYSTEM_DEFAULT, NotificationSoundOption.fromId("unknown"))
        assertEquals(NotificationSoundOption.SYSTEM_DEFAULT, NotificationSoundOption.fromId(null))
        assertNull(NotificationSoundOption.SILENT.rawResId)
        assertNull(NotificationSoundOption.SYSTEM_DEFAULT.rawResId)
    }

    @Test
    fun vibrationPatternFromIdResolvesAndFallsBackToStandard() {
        assertEquals(VibrationPattern.STANDARD, VibrationPattern.fromId("standard"))
        assertEquals(VibrationPattern.GENTLE, VibrationPattern.fromId("gentle"))
        assertEquals(VibrationPattern.DOUBLE, VibrationPattern.fromId("double"))
        assertEquals(VibrationPattern.STRONG, VibrationPattern.fromId("strong"))
        assertEquals(VibrationPattern.OFF, VibrationPattern.fromId("off"))
        assertEquals(VibrationPattern.STANDARD, VibrationPattern.fromId("invalid"))
        assertEquals(VibrationPattern.STANDARD, VibrationPattern.fromId(null))
        assertTrue(VibrationPattern.OFF.timings.isEmpty())
    }

    @Test
    fun defaultPreferencesKeepAdvancedCustomizationLocked() {
        val prefs = UserPreferences()
        assertFalse(prefs.advancedNotificationsUnlocked)
        val customization = prefs.toNotificationCustomization()
        assertFalse(customization.isUnlocked)
        assertEquals(NotificationSoundOption.SOFT_CHIME, customization.soundFor(NotificationTier.NORMAL))
        assertEquals(NotificationSoundOption.CRYSTAL_BELL, customization.soundFor(NotificationTier.HIGH))
        assertEquals(NotificationSoundOption.URGENT_ALERT, customization.soundFor(NotificationTier.URGENT))
    }

    @Test
    fun dynamicChannelIdsAreDistinctAcrossTierSoundAndVibration() {
        val c1 = NotificationHelper.channelIdFor(
            NotificationTier.NORMAL,
            NotificationSoundOption.SOFT_CHIME,
            VibrationPattern.STANDARD
        )
        val c2 = NotificationHelper.channelIdFor(
            NotificationTier.HIGH,
            NotificationSoundOption.SOFT_CHIME,
            VibrationPattern.STANDARD
        )
        val c3 = NotificationHelper.channelIdFor(
            NotificationTier.NORMAL,
            NotificationSoundOption.PULSE_PING,
            VibrationPattern.STANDARD
        )
        val c4 = NotificationHelper.channelIdFor(
            NotificationTier.NORMAL,
            NotificationSoundOption.SOFT_CHIME,
            VibrationPattern.DOUBLE
        )

        assertEquals(c1, "daymark_adv_normal_soft_chime_standard")
        assertNotEquals(c1, c2)
        assertNotEquals(c1, c3)
        assertNotEquals(c1, c4)
    }

    @Test
    fun customizationReturnsIndependentSoundPerTier() {
        val custom = NotificationCustomization(
            isUnlocked = true,
            normalSound = NotificationSoundOption.SILENT,
            highSound = NotificationSoundOption.PULSE_PING,
            urgentSound = NotificationSoundOption.CRYSTAL_BELL,
            vibrationPattern = VibrationPattern.STRONG
        )

        assertEquals(NotificationSoundOption.SILENT, custom.soundFor(NotificationTier.NORMAL))
        assertEquals(NotificationSoundOption.PULSE_PING, custom.soundFor(NotificationTier.HIGH))
        assertEquals(NotificationSoundOption.CRYSTAL_BELL, custom.soundFor(NotificationTier.URGENT))
    }
}

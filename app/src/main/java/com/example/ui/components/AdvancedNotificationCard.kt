package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ads.RewardedAdOutcome
import com.example.ads.RewardedAdUiState
import com.example.data.NotificationCustomization
import com.example.data.NotificationSoundOption
import com.example.data.NotificationTier
import com.example.data.VibrationPattern
import com.example.notifications.NotificationSoundPlayer
import com.example.ui.appString

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdvancedNotificationCard(
    customization: NotificationCustomization,
    adState: RewardedAdUiState,
    lastAdOutcome: RewardedAdOutcome?,
    hasNotificationPermission: Boolean,
    soundPlayer: NotificationSoundPlayer,
    onWatchAdToUnlock: () -> Unit,
    onSelectTierSound: (NotificationTier, NotificationSoundOption) -> Unit,
    onSelectVibration: (VibrationPattern) -> Unit,
    onRequestPermission: () -> Unit,
    onSendTierTestNotification: (NotificationTier) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTier by remember { mutableStateOf(NotificationTier.NORMAL) }

    val cardBorder = if (customization.isUnlocked) {
        BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (customization.isUnlocked) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.18f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        border = cardBorder,
        modifier = modifier
            .fillMaxWidth()
            .testTag("advanced_notifications_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                if (customization.isUnlocked) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (customization.isUnlocked) {
                                Icons.Rounded.LockOpen
                            } else {
                                Icons.Rounded.Lock
                            },
                            contentDescription = null,
                            tint = if (customization.isUnlocked) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = appString(R.string.adv_notif_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (customization.isUnlocked) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Text(
                        text = appString(
                            if (customization.isUnlocked) {
                                R.string.adv_notif_badge_unlocked
                            } else {
                                R.string.adv_notif_badge_locked
                            }
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (customization.isUnlocked) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (!customization.isUnlocked) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = appString(R.string.adv_notif_locked_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))
                LockedFeatureRow(
                    icon = Icons.Rounded.VolumeUp,
                    text = appString(R.string.adv_notif_feature_sounds)
                )
                Spacer(modifier = Modifier.height(6.dp))
                LockedFeatureRow(
                    icon = Icons.Rounded.GraphicEq,
                    text = appString(R.string.adv_notif_feature_priorities)
                )
                Spacer(modifier = Modifier.height(6.dp))
                LockedFeatureRow(
                    icon = Icons.Rounded.Vibration,
                    text = appString(R.string.adv_notif_feature_vibration)
                )

                AnimatedVisibility(
                    visible = lastAdOutcome != null && lastAdOutcome != RewardedAdOutcome.REWARD_EARNED
                ) {
                    val feedbackText = when (lastAdOutcome) {
                        RewardedAdOutcome.SKIPPED -> appString(R.string.ad_feedback_skipped)
                        RewardedAdOutcome.ERROR -> appString(R.string.ad_feedback_error)
                        RewardedAdOutcome.NOT_READY -> appString(R.string.ad_feedback_not_ready)
                        else -> ""
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (lastAdOutcome == RewardedAdOutcome.SKIPPED) {
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .testTag("ad_feedback_banner")
                    ) {
                        Text(
                            text = feedbackText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (lastAdOutcome == RewardedAdOutcome.SKIPPED) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                val isBusy = adState is RewardedAdUiState.Loading || adState is RewardedAdUiState.Showing
                Button(
                    onClick = onWatchAdToUnlock,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("watch_ad_unlock_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = appString(R.string.adv_notif_loading_ad),
                            style = MaterialTheme.typography.labelLarge
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PlayCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = appString(R.string.adv_notif_watch_ad_button),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            } else {
                AnimatedVisibility(visible = lastAdOutcome == RewardedAdOutcome.REWARD_EARNED) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                            .testTag("ad_unlocked_banner")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = appString(R.string.ad_feedback_unlocked),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = appString(R.string.adv_notif_priority_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NotificationTier.entries.forEach { tier ->
                        val isSelected = selectedTier == tier
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable(role = Role.Tab) { selectedTier = tier }
                                .testTag("tier_tab_${tier.channelKey}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = appString(tier.labelRes),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                val tierMappingRes = when (selectedTier) {
                    NotificationTier.NORMAL -> R.string.adv_notif_tier_mapping_normal
                    NotificationTier.HIGH -> R.string.adv_notif_tier_mapping_high
                    NotificationTier.URGENT -> R.string.adv_notif_tier_mapping_urgent
                }
                Text(
                    text = "${appString(R.string.adv_notif_sound_label)} · ${appString(tierMappingRes)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(8.dp))
                val activeSound = customization.soundFor(selectedTier)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    NotificationSoundOption.entries.forEach { sound ->
                        val isSelected = activeSound == sound
                        val soundLabel = appString(sound.labelRes)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.2.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clickable {
                                    onSelectTierSound(selectedTier, sound)
                                    soundPlayer.previewSound(context, sound)
                                }
                                .testTag("sound_option_${selectedTier.channelKey}_${sound.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 2.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSelected) {
                                        Icons.Rounded.RadioButtonChecked
                                    } else {
                                        Icons.Rounded.RadioButtonUnchecked
                                    },
                                    contentDescription = null,
                                    tint = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = soundLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                if (sound != NotificationSoundOption.SILENT) {
                                    IconButton(
                                        onClick = { soundPlayer.previewSound(context, sound) },
                                        modifier = Modifier.testTag(
                                            "preview_sound_${selectedTier.channelKey}_${sound.id}"
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = appString(
                                                R.string.cd_preview_sound,
                                                soundLabel
                                            ),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier.size(48.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.VolumeOff,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Vibration,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = appString(R.string.adv_notif_vibration_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VibrationPattern.entries.forEach { pattern ->
                        val isSelected = customization.vibrationPattern == pattern
                        val patternLabel = appString(pattern.labelRes)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                onSelectVibration(pattern)
                                soundPlayer.previewVibration(context, pattern)
                            },
                            label = { Text(patternLabel) },
                            modifier = Modifier.testTag("vibration_option_${pattern.id}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        if (!hasNotificationPermission) {
                            onRequestPermission()
                        } else {
                            soundPlayer.previewSound(context, activeSound)
                            soundPlayer.previewVibration(context, customization.vibrationPattern)
                            onSendTierTestNotification(selectedTier)
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("test_tier_notification_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (hasNotificationPermission) {
                            appString(
                                R.string.adv_notif_test_tier_button,
                                appString(selectedTier.labelRes)
                            )
                        } else {
                            appString(R.string.settings_grant_perm)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun LockedFeatureRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

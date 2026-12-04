package com.choom.app.ui.screens

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.choom.app.core.datastore.BackupFrequency
import com.choom.app.core.design.components.ChoomBrandMark
import com.choom.app.core.design.components.ChoomButton
import com.choom.app.core.design.components.ChoomButtonVariant
import com.choom.app.core.design.components.ChoomCard
import com.choom.app.core.design.components.ChoomFilterChip
import com.choom.app.core.design.components.ChoomTagBadge
import com.choom.app.core.design.theme.ChoomMonoStyle
import com.choom.app.core.design.theme.ChoomSpacing
import com.choom.app.core.design.theme.ChoomTheme
import com.choom.app.core.design.theme.ThemeId

private enum class OnboardingStep(val title: String) {
    WELCOME("Welcome"),
    PERMISSIONS("Permissions"),
    BACKUP("Automatic backup")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    selectedThemeId: ThemeId,
    hasAudioPermission: Boolean,
    hasNotificationPermission: Boolean = true,
    hasUnrestrictedBatteryAccess: Boolean = true,
    backupFrequency: BackupFrequency = BackupFrequency.WEEKLY,
    onSelectTheme: (ThemeId) -> Unit,
    onRequestAudioPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit = {},
    onRequestBatteryOptimization: () -> Unit = {},
    onAddFolderClick: () -> Unit,
    onSelectBackupFrequency: (BackupFrequency) -> Unit = {},
    onContinueToLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens
    var stepIndex by rememberSaveable { mutableIntStateOf(0) }
    val steps = OnboardingStep.entries
    val activeStep = steps[stepIndex.coerceIn(0, steps.lastIndex)]

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.colors.background)
            .padding(ChoomSpacing.space5),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space4)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Step ${stepIndex + 1} of ${steps.size} · ${activeStep.title}",
                        style = ChoomMonoStyle,
                        color = tokens.colors.textSecondary
                    )
                    ChoomTagBadge(text = selectedThemeId.displayName, highlighted = true)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
                ) {
                    steps.forEachIndexed { idx, _ ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    if (idx <= stepIndex) tokens.colors.actionPrimary
                                    else tokens.colors.surfaceAlt
                                )
                        )
                    }
                }
            }

            when (activeStep) {
                OnboardingStep.WELCOME -> {
                    Spacer(modifier = Modifier.height(ChoomSpacing.space1))
                    ChoomBrandMark(markSize = 28.dp, fontSize = 24.sp)
                    Text(
                        text = "Your music. Your space.",
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.colors.textSecondary
                    )
                    Text(
                        text = "CHOOM plays local audio stored on your phone, SD card, or supported USB drives. Everything stays offline with no account or telemetry.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = tokens.colors.textPrimary
                    )

                    ChoomCard(emphasized = true) {
                        Text(
                            text = "Choose your visual identity",
                            style = MaterialTheme.typography.titleLarge,
                            color = tokens.colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(ChoomSpacing.space1))
                        Text(
                            text = "Neo-Brutalism is active by default and adapts highlights smoothly to each song's cover art. Switch anytime in Settings.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
                        ) {
                            ThemeId.entries.forEach { theme ->
                                val isSelected = theme == selectedThemeId
                                ChoomButton(
                                    onClick = { onSelectTheme(theme) },
                                    variant = if (isSelected) ChoomButtonVariant.PRIMARY else ChoomButtonVariant.OUTLINED,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(theme.displayName)
                                }
                            }
                        }
                    }
                }

                OnboardingStep.PERMISSIONS -> {
                    Text(
                        text = "Permissions",
                        style = MaterialTheme.typography.displayMedium,
                        color = tokens.colors.textPrimary,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Grant storage, notification, and unrestricted battery permissions so CHOOM scans your library, shows playback controls, and keeps playing without getting force-stopped.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = tokens.colors.textSecondary
                    )

                    // Audio storage permission
                    ChoomCard(emphasized = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "MediaStore audio access",
                                style = MaterialTheme.typography.titleLarge,
                                color = tokens.colors.textPrimary
                            )
                            ChoomTagBadge(
                                text = if (hasAudioPermission) "Granted" else "Required",
                                highlighted = hasAudioPermission
                            )
                        }
                        Spacer(modifier = Modifier.height(ChoomSpacing.space1))
                        Text(
                            text = "Scans and plays audio stored on your device, or pick dedicated folders.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                        Column(verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)) {
                            if (!hasAudioPermission) {
                                ChoomButton(
                                    onClick = onRequestAudioPermission,
                                    variant = ChoomButtonVariant.PRIMARY,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Outlined.LockOpen, contentDescription = null)
                                    Text("Grant audio permission")
                                }
                            }
                            ChoomButton(
                                onClick = onAddFolderClick,
                                variant = ChoomButtonVariant.SECONDARY,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Outlined.FolderOpen, contentDescription = null)
                                Text("Add specific folder")
                            }
                        }
                    }

                    // Notification permission
                    ChoomCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Notification permission",
                                style = MaterialTheme.typography.titleLarge,
                                color = tokens.colors.textPrimary
                            )
                            ChoomTagBadge(
                                text = if (hasNotificationPermission) "Enabled" else "Required",
                                highlighted = hasNotificationPermission
                            )
                        }
                        Spacer(modifier = Modifier.height(ChoomSpacing.space1))
                        Text(
                            text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                "Displays persistent play/pause, track skips, and lock-screen media controls."
                            } else {
                                "Playback notifications are enabled automatically on this Android version."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.colors.textSecondary
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                            Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                            ChoomButton(
                                onClick = onRequestNotificationPermission,
                                variant = ChoomButtonVariant.PRIMARY,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Outlined.NotificationsActive, contentDescription = null)
                                Text("Allow notifications")
                            }
                        }
                    }

                    // Unrestricted battery permission
                    ChoomCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Unrestricted battery access",
                                style = MaterialTheme.typography.titleLarge,
                                color = tokens.colors.textPrimary
                            )
                            if (!hasUnrestrictedBatteryAccess) {
                                ChoomTagBadge(
                                    text = "Required",
                                    highlighted = false
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(ChoomSpacing.space1))
                        Text(
                            text = "Prevents your device manager from force-stopping audio playback in the background.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.colors.textSecondary
                        )
                        if (!hasUnrestrictedBatteryAccess) {
                            Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                            ChoomButton(
                                onClick = onRequestBatteryOptimization,
                                variant = ChoomButtonVariant.PRIMARY,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Outlined.BatteryChargingFull, contentDescription = null)
                                Text("Allow unrestricted battery")
                            }
                        }
                    }
                }

                OnboardingStep.BACKUP -> {
                    Text(
                        text = "Automatic backup",
                        style = MaterialTheme.typography.displayMedium,
                        color = tokens.colors.textPrimary,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "CHOOM automatically saves backups of your playlists, favorites, lyrics, and history to Documents/CHOOM in the background — no reminders needed. Your last playback queue is always restored on launch.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = tokens.colors.textSecondary
                    )

                    ChoomCard(emphasized = true) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Backup, contentDescription = null, tint = tokens.colors.actionPrimary)
                            Text(
                                text = "Auto-backup schedule",
                                style = MaterialTheme.typography.titleLarge,
                                color = tokens.colors.textPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(ChoomSpacing.space2))
                        Text(
                            text = backupFrequency.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2),
                            verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
                        ) {
                            BackupFrequency.entries.forEach { freq ->
                                ChoomFilterChip(
                                    label = freq.label,
                                    selected = backupFrequency == freq,
                                    onClick = { onSelectBackupFrequency(freq) }
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(ChoomSpacing.space3))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
        ) {
            if (stepIndex > 0) {
                ChoomButton(
                    onClick = { stepIndex-- },
                    variant = ChoomButtonVariant.OUTLINED,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Back")
                }
            }
            if (stepIndex < steps.lastIndex) {
                ChoomButton(
                    onClick = { stepIndex++ },
                    variant = ChoomButtonVariant.PRIMARY,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Next")
                }
            } else {
                ChoomButton(
                    onClick = onContinueToLibrary,
                    variant = ChoomButtonVariant.PRIMARY,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Continue to library")
                }
            }
        }
    }
}

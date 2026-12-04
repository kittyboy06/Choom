package com.choom.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.choom.app.BuildConfig
import com.choom.app.core.design.components.ChoomBrandMark
import com.choom.app.core.design.components.ChoomButton
import com.choom.app.core.design.components.ChoomButtonVariant
import com.choom.app.core.design.components.ChoomCard
import com.choom.app.core.design.components.ChoomIconButton
import com.choom.app.core.design.components.ChoomScanProgressCard
import com.choom.app.core.design.components.ChoomTagBadge
import com.choom.app.core.design.theme.ChoomMonoStyle
import com.choom.app.core.design.theme.ChoomSpacing
import com.choom.app.core.design.theme.ChoomTheme
import com.choom.app.ui.model.SleepTimerMode
import com.choom.app.ui.state.ChoomAppUiState

private data class MoreMenuTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val badge: String? = null,
    val onClick: () -> Unit
)

@Composable
fun MoreMenuScreen(
    state: ChoomAppUiState,
    hasAudioPermission: Boolean,
    hasUnrestrictedBatteryAccess: Boolean,
    onOpenEqualizer: () -> Unit,
    onSetSleepTimerMinutes: (Int) -> Unit,
    onSetSleepTimerEndOfTrack: () -> Unit,
    onCancelSleepTimer: () -> Unit,
    onToggleScan: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBackupRestore: () -> Unit = {},
    onOpenFolders: () -> Unit,
    onOpenHelpInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens
    var showSleepTimerDialog by remember { mutableStateOf(false) }

    val sleepBadge = when (val timer = state.sleepTimer) {
        SleepTimerMode.Off -> null
        SleepTimerMode.EndOfTrack -> "Track end"
        is SleepTimerMode.Countdown -> {
            val mins = timer.remainingSeconds / 60
            val secs = timer.remainingSeconds % 60
            "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
        }
    }

    val eqName = if (state.audioEffects.bypassEnabled) {
        "Bypassed"
    } else {
        state.audioEffects.profiles.firstOrNull { it.id == state.audioEffects.activeProfileId }?.name ?: "Active"
    }

    val tiles = listOf(
        MoreMenuTile(
            title = "Equalizer",
            subtitle = eqName,
            icon = Icons.Outlined.Equalizer,
            onClick = onOpenEqualizer
        ),
        MoreMenuTile(
            title = "Sleep timer",
            subtitle = sleepBadge ?: "Off",
            icon = Icons.Outlined.Bedtime,
            badge = if (sleepBadge != null) "Active" else null,
            onClick = { showSleepTimerDialog = true }
        ),
        MoreMenuTile(
            title = if (state.scanStatus.isScanning) "Stop scan" else "Scan",
            subtitle = if (state.scanStatus.isScanning) {
                "${state.scanStatus.scannedCount} files"
            } else {
                "${state.tracks.size} songs"
            },
            icon = Icons.Outlined.Refresh,
            badge = if (!hasAudioPermission) "Allow" else null,
            onClick = onToggleScan
        ),
        MoreMenuTile(
            title = "Settings",
            subtitle = state.themeId.displayName,
            icon = Icons.Outlined.Settings,
            badge = if (!hasUnrestrictedBatteryAccess) "Battery" else null,
            onClick = onOpenSettings
        ),
        MoreMenuTile(
            title = "Backup & restore",
            subtitle = state.backupFrequency.label,
            icon = Icons.Outlined.Backup,
            onClick = onOpenBackupRestore
        ),
        MoreMenuTile(
            title = "Folders",
            subtitle = "${state.folders.size} sources",
            icon = Icons.Outlined.Folder,
            onClick = onOpenFolders
        ),
        MoreMenuTile(
            title = "Help & Info",
            subtitle = "Offline guide",
            icon = Icons.AutoMirrored.Outlined.HelpOutline,
            onClick = onOpenHelpInfo
        )
    )

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = modifier
            .fillMaxSize()
            .background(tokens.colors.background),
        contentPadding = PaddingValues(
            start = ChoomSpacing.space4,
            end = ChoomSpacing.space4,
            top = ChoomSpacing.space4,
            bottom = 112.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2),
        verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
    ) {
        item(span = { GridItemSpan(3) }) {
            Column(verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space1)) {
                Text(
                    text = "Tools & Menu",
                    style = MaterialTheme.typography.headlineLarge,
                    color = tokens.colors.textPrimary,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "Equalizer, sleep timer, scan, settings, backup, folders, and app info.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.colors.textSecondary
                )
            }
        }

        if (state.scanStatus.isScanning) {
            item(span = { GridItemSpan(3) }) {
                ChoomScanProgressCard(
                    sourceLabel = state.scanStatus.sourceLabel,
                    scannedCount = state.scanStatus.scannedCount,
                    totalCount = state.scanStatus.totalCount,
                    skippedCount = state.scanStatus.skippedCount,
                    isScanning = true,
                    onCancelScan = onToggleScan
                )
            }
        }

        if (sleepBadge != null) {
            item(span = { GridItemSpan(3) }) {
                ChoomCard(borderColor = tokens.colors.actionSecondary) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sleep timer active",
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.colors.textPrimary
                            )
                            Text(
                                text = if (state.sleepTimer is SleepTimerMode.EndOfTrack) {
                                    "Playback will pause after the current song finishes."
                                } else {
                                    "Pausing in $sleepBadge"
                                },
                                style = ChoomMonoStyle,
                                color = tokens.colors.textSecondary
                            )
                        }
                        ChoomButton(
                            onClick = onCancelSleepTimer,
                            variant = ChoomButtonVariant.OUTLINED
                        ) {
                            Text("Cancel")
                        }
                    }
                }
            }
        }

        items(tiles, key = { it.title }) { tile ->
            ChoomCard(
                onClick = tile.onClick,
                emphasized = tile.badge != null,
                modifier = Modifier.height(132.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Icon(
                            imageVector = tile.icon,
                            contentDescription = tile.title,
                            tint = if (tokens.isDark) tokens.colors.actionPrimary else tokens.colors.textPrimary,
                            modifier = Modifier
                                .size(28.dp)
                                .align(Alignment.Center)
                        )
                        if (tile.badge != null) {
                            ChoomTagBadge(
                                text = tile.badge,
                                highlighted = true,
                                modifier = Modifier.align(Alignment.TopEnd)
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = tile.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = tokens.colors.textPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = tile.subtitle,
                            style = ChoomMonoStyle,
                            color = tokens.colors.textSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (showSleepTimerDialog) {
        SleepTimerDialog(
            currentTimer = state.sleepTimer,
            onSelectMinutes = { mins ->
                onSetSleepTimerMinutes(mins)
                showSleepTimerDialog = false
            },
            onSelectEndOfTrack = {
                onSetSleepTimerEndOfTrack()
                showSleepTimerDialog = false
            },
            onCancelTimer = {
                onCancelSleepTimer()
                showSleepTimerDialog = false
            },
            onDismiss = { showSleepTimerDialog = false }
        )
    }
}

@Composable
private fun SleepTimerDialog(
    currentTimer: SleepTimerMode,
    onSelectMinutes: (Int) -> Unit,
    onSelectEndOfTrack: () -> Unit,
    onCancelTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = ChoomTheme.tokens
    Dialog(onDismissRequest = onDismiss) {
        ChoomCard(
            emphasized = true,
            backgroundColor = tokens.colors.surfaceRaised,
            cornerRadius = tokens.shapes.dialogRadius
        ) {
            Text(
                text = "Sleep timer",
                style = MaterialTheme.typography.headlineMedium,
                color = tokens.colors.textPrimary
            )
            Spacer(modifier = Modifier.height(ChoomSpacing.space1))
            Text(
                text = "Automatically pause playback after a duration or when the active track finishes.",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.colors.textSecondary
            )
            Spacer(modifier = Modifier.height(ChoomSpacing.space3))

            val presets = listOf(15, 30, 45, 60)
            Column(verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
                ) {
                    presets.take(2).forEach { mins ->
                        ChoomButton(
                            onClick = { onSelectMinutes(mins) },
                            variant = ChoomButtonVariant.OUTLINED,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("$mins min")
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
                ) {
                    presets.drop(2).forEach { mins ->
                        ChoomButton(
                            onClick = { onSelectMinutes(mins) },
                            variant = ChoomButtonVariant.OUTLINED,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("$mins min")
                        }
                    }
                }
                ChoomButton(
                    onClick = onSelectEndOfTrack,
                    variant = if (currentTimer is SleepTimerMode.EndOfTrack) {
                        ChoomButtonVariant.PRIMARY
                    } else {
                        ChoomButtonVariant.SECONDARY
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Pause after current song")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
                ) {
                    if (currentTimer != SleepTimerMode.Off) {
                        ChoomButton(
                            onClick = onCancelTimer,
                            variant = ChoomButtonVariant.OUTLINED,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Turn off")
                        }
                    }
                    ChoomButton(
                        onClick = onDismiss,
                        variant = ChoomButtonVariant.OUTLINED,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

@Composable
fun HelpInfoScreen(
    state: ChoomAppUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.colors.background),
        contentPadding = PaddingValues(ChoomSpacing.space4),
        verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
            ) {
                ChoomIconButton(onClick = onBack, outlined = tokens.elevation.usesHardShadow) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = "Help & Info",
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.colors.textPrimary,
                    modifier = Modifier.semantics { heading() }
                )
            }
        }

        item {
            ChoomCard(emphasized = true) {
                ChoomBrandMark(markSize = 26.dp, fontSize = 22.sp)
                Spacer(modifier = Modifier.height(ChoomSpacing.space2))
                Text(
                    text = "Version ${BuildConfig.VERSION_NAME} · 100% Offline Audio Player",
                    style = ChoomMonoStyle,
                    color = tokens.colors.textSecondary
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space2))
                Text(
                    text = "CHOOM never uploads data, requires no accounts, and keeps all music, lyrics, playlists, stats, and automatic backups local to your device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.colors.textPrimary
                )
            }
        }

        item {
            ChoomCard {
                Text(
                    text = "Quick guide",
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space2))
                val tips = listOf(
                    "Playing tab: Neo-Brutalism highlights and background adapt automatically to an adjacent color from your cover art. Use Add to playlist, Lyrics, Info, Equalizer, and Volume directly on screen.",
                    "Queue tab: Switch or create named queues (A, B, or custom) from the dropdown, check total songs and minutes, and drag the handle on any song to reorder.",
                    "Browse tab: Switch between Albums and Artists. Multi-artist tags separated by commas (e.g. Artist A, Artist B) are indexed under every artist.",
                    "Playlists tab: Access All Songs, Favorites, and custom playlists in one place.",
                    "Automatic backups: Scheduled archives save automatically into Documents/CHOOM without reminders."
                )
                tips.forEach { tip ->
                    Text(
                        text = "• $tip",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.colors.textSecondary,
                        modifier = Modifier.padding(bottom = ChoomSpacing.space2)
                    )
                }
            }
        }

        item {
            ChoomCard {
                Text(
                    text = "Library summary",
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space1))
                Text(
                    text = "${state.tracks.size} tracks · ${state.albums.size} albums · ${state.artists.size} artists · ${state.playlists.size} playlists",
                    style = ChoomMonoStyle,
                    color = tokens.colors.textSecondary
                )
                Text(
                    text = "Latest backup: ${state.lastBackupLabel}",
                    style = ChoomMonoStyle,
                    color = tokens.colors.textSubtle
                )
            }
        }
    }
}

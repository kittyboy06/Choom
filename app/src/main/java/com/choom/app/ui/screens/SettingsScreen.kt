package com.choom.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.choom.app.core.design.components.ChoomButton
import com.choom.app.core.design.components.ChoomButtonVariant
import com.choom.app.core.design.components.ChoomCard
import com.choom.app.core.design.components.ChoomConfirmDialog
import com.choom.app.core.design.components.ChoomFilterChip
import com.choom.app.core.design.components.ChoomScanProgressCard
import com.choom.app.core.design.components.ChoomTagBadge
import com.choom.app.core.design.components.ChoomTextField
import com.choom.app.core.design.components.choomHardShadow
import com.choom.app.core.design.theme.ChoomMonoStyle
import com.choom.app.core.design.theme.ChoomSpacing
import com.choom.app.core.design.theme.ChoomTheme
import com.choom.app.core.design.theme.ThemeId
import com.choom.app.core.design.theme.tokensFor
import com.choom.app.ui.state.ChoomAppUiState

@Composable
fun SettingsScreen(
    state: ChoomAppUiState,
    hasAudioPermission: Boolean,
    onSelectTheme: (ThemeId) -> Unit,
    onToggleRestoreQueue: (Boolean) -> Unit,
    onToggleArtworkAmbience: (Boolean) -> Unit,
    onToggleScan: () -> Unit,
    onRequestAudioPermission: () -> Unit,
    onAddFolderClick: () -> Unit,
    onClearHistory: () -> Unit = {},
    onOpenAudioEffects: () -> Unit = {},
    onOpenStats: () -> Unit = {},
    onOpenBackupRestore: () -> Unit = {},
    onAddExcludedFolder: (String) -> Unit = {},
    onRemoveExcludedFolder: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens
    var showClearHistoryConfirm by remember { mutableStateOf(false) }
    var showExcludeDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.colors.background),
        contentPadding = PaddingValues(
            start = ChoomSpacing.space4,
            end = ChoomSpacing.space4,
            top = ChoomSpacing.space4,
            bottom = 112.dp
        ),
        verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space4)
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineLarge,
                color = tokens.colors.textPrimary,
                modifier = Modifier.semantics { heading() }
            )
        }

        // Dual-identity live theme switcher with real token previews (Section 25.4)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)) {
                Text(
                    text = "Visual identity",
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.colors.textPrimary
                )
                Text(
                    text = "Switches immediately without interrupting playback or losing queue state.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.colors.textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
                ) {
                    ThemeId.entries.forEach { candidate ->
                        ThemePreviewCard(
                            targetThemeId = candidate,
                            isSelected = state.themeId == candidate,
                            onSelect = { onSelectTheme(candidate) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Storage & scan
        item {
            Column(verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)) {
                Text(
                    text = "Storage & scanning",
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.colors.textPrimary
                )
                ChoomScanProgressCard(
                    sourceLabel = state.scanStatus.sourceLabel,
                    scannedCount = state.scanStatus.scannedCount,
                    totalCount = state.scanStatus.totalCount,
                    skippedCount = state.scanStatus.skippedCount,
                    isScanning = state.scanStatus.isScanning,
                    onCancelScan = onToggleScan
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
                ) {
                    ChoomButton(
                        onClick = onToggleScan,
                        variant = ChoomButtonVariant.PRIMARY,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (state.scanStatus.isScanning) "Pause scan" else "Rescan library")
                    }
                    ChoomButton(
                        onClick = onAddFolderClick,
                        variant = ChoomButtonVariant.OUTLINED,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Add folder")
                    }
                }
                if (!hasAudioPermission) {
                    ChoomButton(
                        onClick = onRequestAudioPermission,
                        variant = ChoomButtonVariant.SECONDARY,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Grant MediaStore audio permission")
                    }
                }

                ChoomCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Excluded MediaStore folders",
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.colors.textPrimary
                            )
                            Text(
                                text = if (state.excludedFolderPatterns.isEmpty()) {
                                    "Skip ringtones, voice notes, or messaging folders by path name."
                                } else {
                                    "Tap an exclusion chip to remove it and rescan."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.colors.textSecondary
                            )
                        }
                        ChoomButton(
                            onClick = { showExcludeDialog = true },
                            variant = ChoomButtonVariant.OUTLINED
                        ) {
                            Text("Exclude")
                        }
                    }
                    if (state.excludedFolderPatterns.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(ChoomSpacing.space2))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)) {
                            items(state.excludedFolderPatterns.toList().sorted()) { pattern ->
                                ChoomFilterChip(
                                    label = "✕ $pattern",
                                    selected = true,
                                    onClick = { onRemoveExcludedFolder(pattern) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Playback & appearance preferences
        item {
            ChoomCard {
                Text(
                    text = "Playback & presentation",
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                PreferenceToggleRow(
                    title = "Restore last queue on launch",
                    subtitle = "Reopen previous queue and playback position after process stop.",
                    checked = state.restoreQueueOnLaunch,
                    onCheckedChange = onToggleRestoreQueue
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                PreferenceToggleRow(
                    title = "Artwork ambient framing",
                    subtitle = "Apply theme-specific lighting or plate around Now Playing artwork.",
                    checked = state.artworkAmbienceEnabled,
                    onCheckedChange = onToggleArtworkAmbience
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                ChoomButton(
                    onClick = onOpenAudioEffects,
                    variant = ChoomButtonVariant.OUTLINED,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val activeProfileName = state.audioEffects.profiles
                        .firstOrNull { it.id == state.audioEffects.activeProfileId }
                        ?.name ?: "Speaker"
                    val eqSummary = if (state.audioEffects.bypassEnabled) "Bypassed" else activeProfileName
                    Text("Audio effects & EQ ($eqSummary)")
                }
            }
        }

        // Listening statistics & history
        item {
            ChoomCard {
                Text(
                    text = "Listening statistics",
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space1))
                Text(
                    text = "Tracked locally on device. Skips under 5 seconds are excluded.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.colors.textSecondary
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space2))
                val totalMinutes = (state.totalListeningMs / 60_000L).coerceAtLeast(0L)
                Text(
                    text = "$totalMinutes min listened · ${state.topPlayedCount} played tracks · ${state.completedPlaysCount} completed",
                    style = ChoomMonoStyle,
                    color = if (tokens.isDark) tokens.colors.actionPrimary else tokens.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
                ) {
                    ChoomButton(
                        onClick = onOpenStats,
                        variant = ChoomButtonVariant.SECONDARY,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("View full stats")
                    }
                    ChoomButton(
                        onClick = { showClearHistoryConfirm = true },
                        variant = ChoomButtonVariant.OUTLINED,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Clear history")
                    }
                }
            }
        }

        // Backup & restore flow (Section 22)
        item {
            ChoomCard {
                Text(
                    text = "Backup & restore",
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space1))
                Text(
                    text = "Exports selectable playlists, favorites, lyrics, history, queue, and settings via SAF without copying audio files.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.colors.textSecondary
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space2))
                Text(
                    text = "Latest: ${state.lastBackupLabel}",
                    style = ChoomMonoStyle,
                    color = tokens.colors.textSubtle
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                ChoomButton(
                    onClick = onOpenBackupRestore,
                    variant = ChoomButtonVariant.SECONDARY,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Manage backup & restore")
                }
            }
        }
    }

    if (showClearHistoryConfirm) {
        ChoomConfirmDialog(
            title = "Clear listening history?",
            body = "Play counts, recent playback order, and listening duration stats will be reset to zero. Your library and playlists remain intact.",
            confirmLabel = "Clear history",
            isDestructive = true,
            onConfirm = {
                onClearHistory()
                showClearHistoryConfirm = false
            },
            onDismiss = { showClearHistoryConfirm = false }
        )
    }

    if (showExcludeDialog) {
        var pattern by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showExcludeDialog = false }) {
            ChoomCard(
                emphasized = true,
                backgroundColor = tokens.colors.surfaceRaised,
                cornerRadius = tokens.shapes.dialogRadius
            ) {
                Text(
                    text = "Exclude MediaStore folder",
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space2))
                Text(
                    text = "Tracks whose MediaStore path contains this text (case-insensitive) will be skipped during scans.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.colors.textSecondary
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                ChoomTextField(
                    value = pattern,
                    onValueChange = { pattern = it },
                    label = "Folder name or path fragment",
                    placeholder = "WhatsApp Audio"
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space4))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
                ) {
                    ChoomButton(
                        onClick = { showExcludeDialog = false },
                        variant = ChoomButtonVariant.OUTLINED,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    ChoomButton(
                        onClick = {
                            onAddExcludedFolder(pattern)
                            showExcludeDialog = false
                        },
                        enabled = pattern.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Exclude & scan")
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewCard(
    targetThemeId: ThemeId,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val preview = tokensFor(targetThemeId)
    val activeTokens = ChoomTheme.tokens
    val shape = RoundedCornerShape(preview.shapes.cardRadius)
    val outerBorder = if (isSelected) {
        if (activeTokens.isDark) activeTokens.colors.actionPrimary else activeTokens.colors.border
    } else {
        preview.colors.border
    }

    Column(
        modifier = modifier
            .choomHardShadow(
                enabled = preview.elevation.usesHardShadow,
                offset = preview.elevation.shadowSmallOffset,
                cornerRadius = preview.shapes.cardRadius,
                shadowColor = preview.colors.border
            )
            .clip(shape)
            .background(preview.colors.background, shape)
            .border(
                width = if (isSelected) 2.5.dp else preview.elevation.cardBorderWidth,
                color = outerBorder,
                shape = shape
            )
            .clickable(onClick = onSelect)
            .semantics { selected = isSelected }
            .padding(ChoomSpacing.space3),
        verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = targetThemeId.displayName,
                style = MaterialTheme.typography.titleMedium,
                color = preview.colors.textPrimary
            )
            if (isSelected) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Active theme",
                    tint = if (preview.isDark) preview.colors.actionPrimary else preview.colors.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Sample track row preview using actual theme tokens
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(preview.shapes.buttonRadius))
                .background(preview.colors.selected)
                .border(
                    width = preview.elevation.dividerWidth,
                    color = if (preview.isDark) preview.colors.actionPrimary else preview.colors.border,
                    shape = RoundedCornerShape(preview.shapes.buttonRadius)
                )
                .padding(ChoomSpacing.space2),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.GraphicEq,
                contentDescription = null,
                tint = preview.colors.onSelected,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(ChoomSpacing.space2))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Midnight Signal",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (preview.isDark) preview.colors.textPrimary else preview.colors.onSelected
                )
                Text(
                    text = "03:42 · FLAC",
                    style = ChoomMonoStyle,
                    color = if (preview.isDark) preview.colors.textSecondary else preview.colors.onSelected
                )
            }
        }

        // Sample primary & secondary button swatches
        Row(horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .clip(RoundedCornerShape(preview.shapes.buttonRadius))
                    .background(preview.colors.actionPrimary)
                    .border(
                        width = preview.elevation.buttonBorderWidth,
                        color = preview.colors.border,
                        shape = RoundedCornerShape(preview.shapes.buttonRadius)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Play",
                    style = MaterialTheme.typography.labelSmall,
                    color = preview.colors.onActionPrimary
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .clip(RoundedCornerShape(preview.shapes.buttonRadius))
                    .background(preview.colors.surface)
                    .border(
                        width = preview.elevation.buttonBorderWidth,
                        color = preview.colors.border,
                        shape = RoundedCornerShape(preview.shapes.buttonRadius)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Queue",
                    style = MaterialTheme.typography.labelSmall,
                    color = preview.colors.textPrimary
                )
            }
        }

        ChoomTagBadge(
            text = if (isSelected) "Active" else "Preview",
            highlighted = isSelected
        )
    }
}

@Composable
private fun PreferenceToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = ChoomTheme.tokens
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = ChoomSpacing.space3)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = tokens.colors.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.colors.textSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

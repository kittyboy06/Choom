package com.choom.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.VerifiedUser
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.choom.app.backup.BackupSelection
import com.choom.app.backup.RestoreMode
import com.choom.app.core.datastore.BackupFrequency
import com.choom.app.core.design.components.ChoomButton
import com.choom.app.core.design.components.ChoomButtonVariant
import com.choom.app.core.design.components.ChoomCard
import com.choom.app.core.design.components.ChoomConfirmDialog
import com.choom.app.core.design.components.ChoomErrorBanner
import com.choom.app.core.design.components.ChoomFilterChip
import com.choom.app.core.design.components.ChoomIconButton
import com.choom.app.core.design.components.ChoomTagBadge
import com.choom.app.core.design.theme.ChoomMonoStyle
import com.choom.app.core.design.theme.ChoomSpacing
import com.choom.app.core.design.theme.ChoomTheme
import com.choom.app.ui.state.ChoomAppUiState
import java.text.DateFormat
import java.util.Date

@Composable
fun BackupRestoreScreen(
    state: ChoomAppUiState,
    onBack: () -> Unit,
    onUpdateSelection: ((BackupSelection) -> BackupSelection) -> Unit,
    onSelectRestoreMode: (RestoreMode) -> Unit,
    onExportClick: () -> Unit,
    onInspectArchiveClick: () -> Unit,
    onConfirmRestore: () -> Unit,
    onDismissPreview: () -> Unit,
    onSelectBackupFrequency: (BackupFrequency) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens
    var showApplyConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.colors.background),
        contentPadding = PaddingValues(ChoomSpacing.space4),
        verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space4)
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Backup & restore",
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.colors.textPrimary,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Latest: ${state.lastBackupLabel}",
                        style = ChoomMonoStyle,
                        color = tokens.colors.textSecondary
                    )
                }
            }
        }

        if (state.backupStatusMessage != null) {
            item {
                if (state.backupStatusIsError) {
                    ChoomErrorBanner(
                        title = "Backup / restore notice",
                        message = state.backupStatusMessage,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                } else {
                    ChoomCard(
                        borderColor = tokens.colors.success,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    ) {
                        Text(
                            text = state.backupStatusMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.colors.success
                        )
                    }
                }
            }
        }

        // Backup frequency selector
        item {
            ChoomCard {
                Text(
                    text = "Backup schedule preference",
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space1))
                Text(
                    text = state.backupFrequency.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.colors.textSecondary
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)) {
                    items(BackupFrequency.entries) { freq ->
                        ChoomFilterChip(
                            label = freq.label,
                            selected = state.backupFrequency == freq,
                            onClick = { onSelectBackupFrequency(freq) }
                        )
                    }
                }
            }
        }

        // Data section checkboxes/switches
        item {
            ChoomCard(emphasized = true) {
                Text(
                    text = "Included app data",
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space1))
                Text(
                    text = "Audio files are excluded; playlists, favorites, lyrics, and history store portable track references.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.colors.textSecondary
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space3))

                val sel = state.backupSelection
                BackupToggleRow("Playlists", sel.includePlaylists) { checked ->
                    onUpdateSelection { it.copy(includePlaylists = checked) }
                }
                BackupToggleRow("Favorites", sel.includeFavorites) { checked ->
                    onUpdateSelection { it.copy(includeFavorites = checked) }
                }
                BackupToggleRow("In-app & cached lyrics", sel.includeLyrics) { checked ->
                    onUpdateSelection { it.copy(includeLyrics = checked) }
                }
                BackupToggleRow("Listening history", sel.includeHistory) { checked ->
                    onUpdateSelection { it.copy(includeHistory = checked) }
                }
                BackupToggleRow("Playback queue snapshot", sel.includeQueueSnapshot) { checked ->
                    onUpdateSelection { it.copy(includeQueueSnapshot = checked) }
                }
                BackupToggleRow("Theme & EQ profile settings", sel.includeSettings) { checked ->
                    onUpdateSelection { it.copy(includeSettings = checked) }
                }

                Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
                ) {
                    ChoomButton(
                        onClick = onExportClick,
                        enabled = !state.backupBusy && sel.hasAnySelected,
                        variant = ChoomButtonVariant.PRIMARY,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (state.backupBusy) "Working..." else "Export archive")
                    }
                    ChoomButton(
                        onClick = onInspectArchiveClick,
                        enabled = !state.backupBusy,
                        variant = ChoomButtonVariant.OUTLINED,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Inspect file")
                    }
                }
            }
        }

        val preview = state.backupPreview
        if (preview != null) {
            item {
                val exportedDate = remember(preview.exportedAtMs) {
                    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                        .format(Date(preview.exportedAtMs))
                }
                ChoomCard(borderColor = tokens.colors.actionPrimary) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VerifiedUser,
                                contentDescription = null,
                                tint = tokens.colors.success
                            )
                            Text(
                                text = "Archive verified",
                                style = MaterialTheme.typography.titleLarge,
                                color = tokens.colors.textPrimary
                            )
                        }
                        ChoomTagBadge(
                            text = "v${preview.schemaVersion} · SHA-256 OK",
                            highlighted = true
                        )
                    }

                    Spacer(modifier = Modifier.height(ChoomSpacing.space2))
                    Text(
                        text = "Exported $exportedDate (${(preview.archiveBytes / 1024).coerceAtLeast(1)} KB)",
                        style = ChoomMonoStyle,
                        color = tokens.colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(ChoomSpacing.space2))
                    Text(
                        text = "${preview.playlistCount} playlists · ${preview.favoriteCount} favorites · " +
                            "${preview.lyricsCount} lyrics · ${preview.playEventCount} history events",
                        style = ChoomMonoStyle,
                        color = tokens.colors.textPrimary
                    )
                    Text(
                        text = "Matched ${preview.resolvedTrackRefs} tracks in current library" +
                            if (preview.unresolvedRefs.isNotEmpty()) {
                                " · ${preview.unresolvedRefs.size} unavailable media references preserved for relinking."
                            } else ".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (preview.unresolvedRefs.isNotEmpty()) tokens.colors.warning else tokens.colors.textSecondary
                    )

                    if (preview.conflictingPlaylistNames.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(ChoomSpacing.space2))
                        Text(
                            text = "Existing playlist conflicts (${preview.conflictingPlaylistNames.joinToString()}): " +
                                if (state.restoreMode == RestoreMode.MERGE) {
                                    "Merge will add restored copies safely."
                                } else {
                                    "Replace will overwrite existing playlists."
                                },
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.colors.textSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                    Text(
                        text = "Conflict handling",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(ChoomSpacing.space2))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)) {
                        items(RestoreMode.entries) { mode ->
                            ChoomFilterChip(
                                label = mode.label,
                                selected = state.restoreMode == mode,
                                onClick = { onSelectRestoreMode(mode) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(ChoomSpacing.space1))
                    Text(
                        text = state.restoreMode.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.colors.textSecondary
                    )

                    Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
                    ) {
                        ChoomButton(
                            onClick = onDismissPreview,
                            variant = ChoomButtonVariant.OUTLINED,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel")
                        }
                        ChoomButton(
                            onClick = { showApplyConfirm = true },
                            enabled = !state.backupBusy && state.backupSelection.hasAnySelected,
                            variant = ChoomButtonVariant.SECONDARY,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Apply restore")
                        }
                    }
                }
            }
        }
    }

    if (showApplyConfirm && state.backupPreview != null) {
        ChoomConfirmDialog(
            title = if (state.restoreMode == RestoreMode.REPLACE) {
                "Replace selected app data?"
            } else {
                "Merge backup into library?"
            },
            body = if (state.restoreMode == RestoreMode.REPLACE) {
                "Selected sections will be replaced transactionally from the verified archive. Audio files are never deleted or modified."
            } else {
                "Selected items will be merged alongside existing playlists, favorites, and settings without overwriting audio files."
            },
            confirmLabel = "Restore now",
            isDestructive = state.restoreMode == RestoreMode.REPLACE,
            onConfirm = {
                onConfirmRestore()
                showApplyConfirm = false
            },
            onDismiss = { showApplyConfirm = false }
        )
    }
}

@Composable
private fun BackupToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = ChoomTheme.tokens
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = tokens.colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

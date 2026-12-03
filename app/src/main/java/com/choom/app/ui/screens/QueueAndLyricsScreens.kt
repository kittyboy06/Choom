package com.choom.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.outlined.EditNote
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.choom.app.core.database.entity.LyricsSource
import com.choom.app.core.design.components.ChoomButton
import com.choom.app.core.design.components.ChoomButtonVariant
import com.choom.app.core.design.components.ChoomCard
import com.choom.app.core.design.components.ChoomConfirmDialog
import com.choom.app.core.design.components.ChoomEmptyStateCard
import com.choom.app.core.design.components.ChoomIconButton
import com.choom.app.core.design.components.ChoomTagBadge
import com.choom.app.core.design.components.ChoomTextField
import com.choom.app.core.design.theme.ChoomMonoStyle
import com.choom.app.core.design.theme.ChoomSpacing
import com.choom.app.core.design.theme.ChoomTheme
import com.choom.app.lyrics.ParsedLyrics
import com.choom.app.ui.state.ChoomAppUiState

@Composable
fun QueueScreen(
    state: ChoomAppUiState,
    onBack: () -> Unit,
    onPlayTrack: (String) -> Unit,
    onMoveItem: (Int, Int) -> Unit,
    onRemoveItem: (String) -> Unit,
    onClearUpcoming: () -> Unit,
    onSaveQueueAsPlaylist: (String, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens
    var showClearConfirm by remember { mutableStateOf(false) }
    var showSavePlaylistDialog by remember { mutableStateOf(false) }

    val queueTracks = remember(state.queueTrackIds, state.tracks) {
        state.queueTrackIds.mapNotNull { id -> state.tracks.firstOrNull { it.id == id } }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.colors.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ChoomSpacing.space4, vertical = ChoomSpacing.space3),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
            ) {
                ChoomIconButton(onClick = onBack, outlined = tokens.elevation.usesHardShadow) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text(
                        text = "Queue",
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.colors.textPrimary,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "${queueTracks.size} tracks · Repeat ${state.repeatMode.name.lowercase()}",
                        style = ChoomMonoStyle,
                        color = tokens.colors.textSecondary
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)) {
                if (queueTracks.isNotEmpty()) {
                    ChoomButton(
                        onClick = { showSavePlaylistDialog = true },
                        variant = ChoomButtonVariant.SECONDARY
                    ) {
                        Text("Save")
                    }
                }
                if (queueTracks.size > 1) {
                    ChoomButton(
                        onClick = { showClearConfirm = true },
                        variant = ChoomButtonVariant.OUTLINED
                    ) {
                        Text("Clear")
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = ChoomSpacing.space4,
                end = ChoomSpacing.space4,
                bottom = 112.dp
            ),
            verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
        ) {
            itemsIndexed(queueTracks, key = { _, t -> t.id }) { index, track ->
                val isCurrent = track.id == state.currentTrackId
                val shape = RoundedCornerShape(tokens.shapes.cardRadius)
                val bg = when {
                    isCurrent && !tokens.isDark -> tokens.colors.selected
                    isCurrent && tokens.isDark -> tokens.colors.surfaceAlt
                    else -> tokens.colors.surface
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(bg, shape)
                        .border(
                            width = if (isCurrent && !tokens.isDark) {
                                tokens.elevation.cardBorderWidth
                            } else {
                                tokens.elevation.dividerWidth
                            },
                            color = if (isCurrent && tokens.isDark) {
                                tokens.colors.actionPrimary
                            } else {
                                tokens.colors.border
                            },
                            shape = shape
                        )
                        .clickable { onPlayTrack(track.id) }
                        .padding(horizontal = ChoomSpacing.space3, vertical = ChoomSpacing.space2),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isCurrent) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = "Current track",
                            tint = if (tokens.isDark) tokens.colors.actionPrimary else tokens.colors.textPrimary
                        )
                    } else {
                        Text(
                            text = (index + 1).toString().padStart(2, '0'),
                            style = ChoomMonoStyle,
                            color = tokens.colors.textSubtle
                        )
                    }
                    Spacer(modifier = Modifier.width(ChoomSpacing.space3))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${track.artist} · ${track.durationLabel}",
                            style = ChoomMonoStyle,
                            color = tokens.colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    ChoomIconButton(
                        onClick = { onMoveItem(index, index - 1) },
                        enabled = index > 0
                    ) {
                        Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up")
                    }
                    ChoomIconButton(
                        onClick = { onMoveItem(index, index + 1) },
                        enabled = index < queueTracks.lastIndex
                    ) {
                        Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down")
                    }
                    ChoomIconButton(
                        onClick = { onRemoveItem(track.id) },
                        enabled = queueTracks.size > 1
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Remove from queue")
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        ChoomConfirmDialog(
            title = "Clear upcoming queue?",
            body = "Only the currently playing track will remain in the queue. Your library and playlists are not changed.",
            confirmLabel = "Clear queue",
            isDestructive = true,
            onConfirm = {
                onClearUpcoming()
                showClearConfirm = false
            },
            onDismiss = { showClearConfirm = false }
        )
    }

    if (showSavePlaylistDialog) {
        var plName by remember { mutableStateOf("Queue Mix") }
        var plDesc by remember { mutableStateOf("Saved from playback queue") }
        Dialog(onDismissRequest = { showSavePlaylistDialog = false }) {
            ChoomCard(
                emphasized = true,
                backgroundColor = tokens.colors.surfaceRaised,
                cornerRadius = tokens.shapes.dialogRadius
            ) {
                Text(
                    text = "Save queue as playlist",
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                ChoomTextField(
                    value = plName,
                    onValueChange = { plName = it },
                    label = "Playlist name"
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                ChoomTextField(
                    value = plDesc,
                    onValueChange = { plDesc = it },
                    label = "Description"
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space4))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
                ) {
                    ChoomButton(
                        onClick = { showSavePlaylistDialog = false },
                        variant = ChoomButtonVariant.OUTLINED,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    ChoomButton(
                        onClick = {
                            onSaveQueueAsPlaylist(plName, plDesc)
                            showSavePlaylistDialog = false
                        },
                        enabled = plName.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Create")
                    }
                }
            }
        }
    }
}

@Composable
fun LyricsScreen(
    state: ChoomAppUiState,
    onBack: () -> Unit,
    onSeekToLine: (Int) -> Unit,
    onToggleAutoFollow: () -> Unit,
    onSaveLyrics: (trackId: String, rawText: String) -> Unit = { _, _ -> },
    onDeleteLyrics: (trackId: String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens
    val track = state.currentTrack ?: return
    var showEditDialog by remember { mutableStateOf(false) }

    val parsed = state.parsedLyrics
    val isTimed = parsed is ParsedLyrics.Timed

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.colors.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ChoomSpacing.space4, vertical = ChoomSpacing.space3),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2),
                modifier = Modifier.weight(1f)
            ) {
                ChoomIconButton(onClick = onBack, outlined = tokens.elevation.usesHardShadow) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() }
                    )
                    val sourceLabel = when (parsed) {
                        is ParsedLyrics.Timed -> parsed.source.displayLabel()
                        is ParsedLyrics.Plain -> parsed.source.displayLabel()
                        is ParsedLyrics.Empty -> ""
                    }
                    Text(
                        text = when (parsed) {
                            is ParsedLyrics.Timed -> "${track.artist} · Synchronized LRC ($sourceLabel)"
                            is ParsedLyrics.Plain -> "${track.artist} · Plain text ($sourceLabel)"
                            is ParsedLyrics.Empty -> "${track.artist} · No embedded or saved lyrics"
                        },
                        style = ChoomMonoStyle,
                        color = tokens.colors.textSecondary
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
            ) {
                if (isTimed) {
                    Text(
                        text = "Auto-follow",
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.colors.textSecondary
                    )
                    Switch(
                        checked = state.lyricsAutoFollow,
                        onCheckedChange = { onToggleAutoFollow() }
                    )
                }
                ChoomIconButton(
                    onClick = { showEditDialog = true },
                    outlined = tokens.elevation.usesHardShadow
                ) {
                    Icon(Icons.Outlined.EditNote, contentDescription = "Edit or import lyrics")
                }
            }
        }

        // Content-first calm reading surface (Section 17 of CHOOM_Theme_Design_Specification)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = ChoomSpacing.space5,
                end = ChoomSpacing.space5,
                top = ChoomSpacing.space3,
                bottom = 112.dp
            ),
            verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
        ) {
            when (parsed) {
                is ParsedLyrics.Timed -> {
                    if (parsed.malformedLineCount > 0) {
                        item {
                            Text(
                                text = "${parsed.malformedLineCount} malformed LRC lines skipped.",
                                style = ChoomMonoStyle,
                                color = tokens.colors.warning
                            )
                        }
                    }
                    itemsIndexed(parsed.lines) { index, line ->
                        val isActive = index == state.activeLyricIndex
                        val lineBg = when {
                            isActive && !tokens.isDark -> tokens.colors.selected
                            isActive && tokens.isDark -> tokens.colors.surfaceAlt
                            else -> tokens.colors.background
                        }

                        ChoomCard(
                            backgroundColor = lineBg,
                            borderColor = when {
                                isActive && tokens.isDark -> tokens.colors.actionPrimary
                                isActive && !tokens.isDark -> tokens.colors.border
                                else -> tokens.colors.background
                            },
                            onClick = { onSeekToLine(index) },
                            contentPadding = PaddingValues(
                                horizontal = ChoomSpacing.space3,
                                vertical = ChoomSpacing.space3
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3),
                                verticalAlignment = Alignment.Top
                            ) {
                                ChoomTagBadge(
                                    text = line.timestampLabel,
                                    highlighted = isActive
                                )
                                Text(
                                    text = line.text,
                                    style = if (isActive) {
                                        MaterialTheme.typography.headlineMedium
                                    } else {
                                        MaterialTheme.typography.bodyLarge
                                    },
                                    color = if (isActive) {
                                        if (tokens.isDark) tokens.colors.actionPrimary else tokens.colors.textPrimary
                                    } else {
                                        tokens.colors.textSecondary
                                    }
                                )
                            }
                        }
                    }
                    item {
                        Spacer(modifier = Modifier.height(ChoomSpacing.space4))
                        Text(
                            text = "Tap any timestamped line to seek playback.",
                            style = ChoomMonoStyle,
                            color = tokens.colors.textSubtle
                        )
                    }
                }
                is ParsedLyrics.Plain -> {
                    itemsIndexed(parsed.lines) { _, line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodyLarge,
                            color = tokens.colors.textPrimary
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.height(ChoomSpacing.space4))
                        Text(
                            text = "Unsynchronized lyrics. Add [mm:ss.xx] timestamps in Edit to sync.",
                            style = ChoomMonoStyle,
                            color = tokens.colors.textSubtle
                        )
                    }
                }
                is ParsedLyrics.Empty -> {
                    item {
                        ChoomEmptyStateCard(
                            title = "No lyrics stored locally",
                            description = "Paste plain lyrics or [mm:ss.xx] LRC lines for this track. App-managed lyrics stay local and do not alter your audio file.",
                            actionLabel = "Add lyrics",
                            onAction = { showEditDialog = true }
                        )
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        var draftText by remember(track.id, state.rawLyricsText) {
            mutableStateOf(state.rawLyricsText)
        }
        Dialog(onDismissRequest = { showEditDialog = false }) {
            ChoomCard(
                emphasized = true,
                backgroundColor = tokens.colors.surfaceRaised,
                cornerRadius = tokens.shapes.dialogRadius
            ) {
                Text(
                    text = "App-managed lyrics",
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space2))
                ChoomTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    label = "LRC or plain text",
                    placeholder = "[00:12.00] First line...",
                    singleLine = false
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space4))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
                ) {
                    if (parsed !is ParsedLyrics.Empty) {
                        ChoomButton(
                            onClick = {
                                onDeleteLyrics(track.id)
                                showEditDialog = false
                            },
                            variant = ChoomButtonVariant.DESTRUCTIVE
                        ) {
                            Text("Remove")
                        }
                    }
                    ChoomButton(
                        onClick = { showEditDialog = false },
                        variant = ChoomButtonVariant.OUTLINED,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    ChoomButton(
                        onClick = {
                            onSaveLyrics(track.id, draftText)
                            showEditDialog = false
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}

private fun LyricsSource.displayLabel(): String = when (this) {
    LyricsSource.EMBEDDED -> "Embedded"
    LyricsSource.SIDECAR_LRC -> "Sidecar .lrc"
    LyricsSource.APP_MANAGED -> "App-managed"
}

package com.choom.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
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
    onBack: () -> Unit = {},
    showBackButton: Boolean = false,
    onPlayTrack: (String) -> Unit,
    onSelectQueue: (String) -> Unit = {},
    onActivateQueue: (queueId: String, startTrackId: String?) -> Unit = { _, trackId ->
        if (trackId != null) onPlayTrack(trackId)
    },
    onCreateQueue: (String?) -> Unit = {},
    onRenameQueue: (String, String) -> Unit = { _, _ -> },
    onDeleteQueue: (String) -> Unit = {},
    onMoveItem: (queueId: String, fromIndex: Int, toIndex: Int) -> Unit,
    onRemoveItem: (queueId: String, trackId: String) -> Unit,
    onClearQueue: (queueId: String) -> Unit,
    onSaveQueueAsPlaylist: (String, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens
    var showClearConfirm by remember { mutableStateOf(false) }
    var showSavePlaylistDialog by remember { mutableStateOf(false) }
    var showQueueDropdown by remember { mutableStateOf(false) }
    var showNewQueueDialog by remember { mutableStateOf(false) }
    var showRenameQueueDialog by remember { mutableStateOf(false) }

    val viewedQueue = state.viewedQueue
    val queueId = viewedQueue?.id ?: "queue-a"
    val queueName = viewedQueue?.name ?: "A"
    val isQueueActive = viewedQueue?.isActive ?: true
    val rawTrackIds = viewedQueue?.trackIds ?: state.queueTrackIds

    val queueTracks = remember(rawTrackIds, state.tracks) {
        val byId = state.tracks.associateBy { it.id }
        rawTrackIds.mapNotNull { byId[it] }
    }
    val totalMinutes = remember(queueTracks) {
        val totalMs = queueTracks.sumOf { it.durationMs }
        ((totalMs + 30_000L) / 60_000L).toInt().coerceAtLeast(if (totalMs > 0L) 1 else 0)
    }

    var draggedTrackId by remember(queueId) { mutableStateOf<String?>(null) }
    var dragOffsetY by remember(queueId) { mutableFloatStateOf(0f) }
    var measuredRowHeightPx by remember { mutableIntStateOf(160) }
    val latestTracks by rememberUpdatedState(queueTracks)
    val latestQueueId by rememberUpdatedState(queueId)
    val latestOnMove by rememberUpdatedState(onMoveItem)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.colors.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ChoomSpacing.space4, vertical = ChoomSpacing.space3),
            verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2),
                    modifier = Modifier.weight(1f)
                ) {
                    if (showBackButton) {
                        ChoomIconButton(onClick = onBack, outlined = tokens.elevation.usesHardShadow) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                    Box {
                        val selectorShape = RoundedCornerShape(tokens.shapes.buttonRadius)
                        Row(
                            modifier = Modifier
                                .clip(selectorShape)
                                .background(tokens.colors.surface, selectorShape)
                                .border(tokens.elevation.buttonBorderWidth, tokens.colors.border, selectorShape)
                                .clickable { showQueueDropdown = true }
                                .padding(horizontal = ChoomSpacing.space3, vertical = ChoomSpacing.space2),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space1)
                        ) {
                            Text(
                                text = "Queue: $queueName",
                                style = MaterialTheme.typography.titleLarge,
                                color = tokens.colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.semantics { heading() }
                            )
                            if (isQueueActive) {
                                ChoomTagBadge(text = "Active", highlighted = true)
                            }
                            Icon(
                                imageVector = Icons.Filled.ArrowDropDown,
                                contentDescription = "Switch queue",
                                tint = tokens.colors.textPrimary
                            )
                        }

                        DropdownMenu(
                            expanded = showQueueDropdown,
                            onDismissRequest = { showQueueDropdown = false },
                            modifier = Modifier.background(tokens.colors.surfaceRaised)
                        ) {
                            state.queues.forEach { q ->
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = q.name,
                                                color = tokens.colors.textPrimary
                                            )
                                            Text(
                                                text = "(${q.trackIds.size})",
                                                style = ChoomMonoStyle,
                                                color = tokens.colors.textSecondary
                                            )
                                            if (q.isActive) {
                                                ChoomTagBadge(text = "Active", highlighted = true)
                                            }
                                        }
                                    },
                                    onClick = {
                                        onSelectQueue(q.id)
                                        showQueueDropdown = false
                                    }
                                )
                            }
                            HorizontalDivider(color = tokens.colors.divider)
                            DropdownMenuItem(
                                text = { Text("New queue", color = tokens.colors.textPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Filled.Add, contentDescription = null, tint = tokens.colors.actionPrimary)
                                },
                                onClick = {
                                    showQueueDropdown = false
                                    showNewQueueDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Rename queue", color = tokens.colors.textPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Filled.Edit, contentDescription = null, tint = tokens.colors.textSecondary)
                                },
                                onClick = {
                                    showQueueDropdown = false
                                    showRenameQueueDialog = true
                                }
                            )
                            if (state.queues.size > 1) {
                                DropdownMenuItem(
                                    text = { Text("Delete queue", color = tokens.colors.error) },
                                    leadingIcon = {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = tokens.colors.error)
                                    },
                                    onClick = {
                                        showQueueDropdown = false
                                        onDeleteQueue(queueId)
                                    }
                                )
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)) {
                    if (!isQueueActive && queueTracks.isNotEmpty()) {
                        ChoomButton(
                            onClick = { onActivateQueue(queueId, null) },
                            variant = ChoomButtonVariant.PRIMARY
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Play")
                        }
                    }
                    if (queueTracks.isNotEmpty()) {
                        ChoomButton(
                            onClick = { showSavePlaylistDialog = true },
                            variant = ChoomButtonVariant.SECONDARY
                        ) {
                            Text("Save")
                        }
                    }
                    if (queueTracks.size > 1 || (!isQueueActive && queueTracks.isNotEmpty())) {
                        ChoomButton(
                            onClick = { showClearConfirm = true },
                            variant = ChoomButtonVariant.OUTLINED
                        ) {
                            Text("Clear")
                        }
                    }
                }
            }

            Text(
                text = "${queueTracks.size} songs · $totalMinutes min · Repeat ${state.repeatMode.name.lowercase()}",
                style = ChoomMonoStyle,
                color = tokens.colors.textSecondary
            )
        }

        if (queueTracks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(ChoomSpacing.space4)
            ) {
                ChoomEmptyStateCard(
                    title = "Queue $queueName is empty",
                    description = "Add songs from Playlists, Search, or switch queues from the dropdown above."
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = ChoomSpacing.space4,
                    end = ChoomSpacing.space4,
                    bottom = 112.dp
                ),
                verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
            ) {
                itemsIndexed(queueTracks, key = { _, t -> "$queueId-${t.id}" }) { index, track ->
                    val isCurrent = isQueueActive && track.id == state.currentTrackId
                    val isDragged = draggedTrackId == track.id
                    val shape = RoundedCornerShape(tokens.shapes.cardRadius)
                    val bg = when {
                        isDragged -> tokens.colors.surfaceRaised
                        isCurrent && !tokens.isDark -> tokens.colors.selected
                        isCurrent && tokens.isDark -> tokens.colors.surfaceAlt
                        else -> tokens.colors.surface
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragged) 2f else 0f)
                            .graphicsLayer {
                                translationY = if (isDragged) dragOffsetY else 0f
                            }
                            .onSizeChanged { size ->
                                if (size.height > 0) measuredRowHeightPx = size.height
                            }
                            .clip(shape)
                            .background(bg, shape)
                            .border(
                                width = if (isDragged || (isCurrent && !tokens.isDark)) {
                                    tokens.elevation.cardBorderWidth
                                } else {
                                    tokens.elevation.dividerWidth
                                },
                                color = if (isDragged || (isCurrent && tokens.isDark)) {
                                    tokens.colors.actionPrimary
                                } else {
                                    tokens.colors.border
                                },
                                shape = shape
                            )
                            .clickable {
                                if (isQueueActive) onPlayTrack(track.id) else onActivateQueue(queueId, track.id)
                            }
                            .padding(horizontal = ChoomSpacing.space3, vertical = ChoomSpacing.space2),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DragHandle,
                            contentDescription = "Drag to reorder ${track.title}",
                            tint = tokens.colors.textSecondary,
                            modifier = Modifier
                                .padding(end = ChoomSpacing.space2)
                                .size(24.dp)
                                .pointerInput(track.id, queueId) {
                                    detectVerticalDragGestures(
                                        onDragStart = {
                                            draggedTrackId = track.id
                                            dragOffsetY = 0f
                                        },
                                        onDragEnd = {
                                            draggedTrackId = null
                                            dragOffsetY = 0f
                                        },
                                        onDragCancel = {
                                            draggedTrackId = null
                                            dragOffsetY = 0f
                                        },
                                        onVerticalDrag = { change, dragAmount ->
                                            change.consume()
                                            dragOffsetY += dragAmount
                                            val rowStep = measuredRowHeightPx.toFloat().coerceAtLeast(80f)
                                            val tracksNow = latestTracks
                                            val currentIdx = tracksNow.indexOfFirst { it.id == track.id }
                                            if (currentIdx >= 0) {
                                                if (dragOffsetY > rowStep * 0.65f && currentIdx < tracksNow.lastIndex) {
                                                    latestOnMove(latestQueueId, currentIdx, currentIdx + 1)
                                                    dragOffsetY -= rowStep
                                                } else if (dragOffsetY < -rowStep * 0.65f && currentIdx > 0) {
                                                    latestOnMove(latestQueueId, currentIdx, currentIdx - 1)
                                                    dragOffsetY += rowStep
                                                }
                                            }
                                        }
                                    )
                                }
                        )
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
                            onClick = { onRemoveItem(queueId, track.id) },
                            enabled = !isQueueActive || queueTracks.size > 1
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Remove from queue")
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        ChoomConfirmDialog(
            title = if (isQueueActive) "Clear upcoming queue?" else "Clear queue $queueName?",
            body = if (isQueueActive) {
                "Only the currently playing track will remain in Queue $queueName. Your library and playlists are not changed."
            } else {
                "All tracks will be removed from Queue $queueName."
            },
            confirmLabel = "Clear queue",
            isDestructive = true,
            onConfirm = {
                onClearQueue(queueId)
                showClearConfirm = false
            },
            onDismiss = { showClearConfirm = false }
        )
    }

    if (showNewQueueDialog) {
        val suggestedName = remember(state.queues) {
            val used = state.queues.map { it.name.trim().uppercase() }.toSet()
            ('A'..'Z').firstOrNull { it.toString() !in used }?.toString()
                ?: "Queue ${state.queues.size + 1}"
        }
        var newName by remember { mutableStateOf(suggestedName) }
        Dialog(onDismissRequest = { showNewQueueDialog = false }) {
            ChoomCard(
                emphasized = true,
                backgroundColor = tokens.colors.surfaceRaised,
                cornerRadius = tokens.shapes.dialogRadius
            ) {
                Text(
                    text = "Create new queue",
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                ChoomTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = "Queue name",
                    placeholder = suggestedName
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space4))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
                ) {
                    ChoomButton(
                        onClick = { showNewQueueDialog = false },
                        variant = ChoomButtonVariant.OUTLINED,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    ChoomButton(
                        onClick = {
                            onCreateQueue(newName)
                            showNewQueueDialog = false
                        },
                        enabled = newName.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Create")
                    }
                }
            }
        }
    }

    if (showRenameQueueDialog) {
        var renamed by remember(queueId) { mutableStateOf(queueName) }
        Dialog(onDismissRequest = { showRenameQueueDialog = false }) {
            ChoomCard(
                emphasized = true,
                backgroundColor = tokens.colors.surfaceRaised,
                cornerRadius = tokens.shapes.dialogRadius
            ) {
                Text(
                    text = "Rename queue",
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                ChoomTextField(
                    value = renamed,
                    onValueChange = { renamed = it },
                    label = "Queue name"
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space4))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
                ) {
                    ChoomButton(
                        onClick = { showRenameQueueDialog = false },
                        variant = ChoomButtonVariant.OUTLINED,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    ChoomButton(
                        onClick = {
                            onRenameQueue(queueId, renamed)
                            showRenameQueueDialog = false
                        },
                        enabled = renamed.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Rename")
                    }
                }
            }
        }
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
    onSaveLyrics: (trackId: String, rawText: String) -> Unit = { _, _ -> },
    onDeleteLyrics: (trackId: String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens
    val track = state.currentTrack ?: return
    var showEditDialog by remember { mutableStateOf(false) }

    val parsed = state.parsedLyrics
    val isTimed = parsed is ParsedLyrics.Timed

    val listState = rememberLazyListState()
    var autoFollowPaused by remember(track.id) { mutableStateOf(false) }
    var userScrollToken by remember(track.id) { mutableIntStateOf(0) }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput) {
                    autoFollowPaused = true
                    userScrollToken++
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (autoFollowPaused) {
                    userScrollToken++
                }
                return Velocity.Zero
            }
        }
    }

    // Resume following active lyric line after 3 seconds of user scroll inactivity
    LaunchedEffect(userScrollToken) {
        if (userScrollToken > 0) {
            snapshotFlow { listState.isScrollInProgress }.first { !it }
            delay(3_000L)
            autoFollowPaused = false
        }
    }

    // Keep the currently playing lyric line centered in the viewport
    LaunchedEffect(state.activeLyricIndex, autoFollowPaused, track.id, parsed) {
        if (isTimed && !autoFollowPaused && parsed.lines.isNotEmpty()) {
            val headerCount = if (parsed.malformedLineCount > 0) 1 else 0
            val targetIdx = (headerCount + state.activeLyricIndex)
                .coerceIn(0, headerCount + parsed.lines.lastIndex)
            val viewportHeight = listState.layoutInfo.viewportSize.height
            val visibleItem = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == targetIdx }
            val itemHeight = visibleItem?.size ?: 120
            val centerOffset = if (viewportHeight > 0) {
                -((viewportHeight - itemHeight) / 2).coerceAtLeast(0)
            } else 0
            listState.animateScrollToItem(targetIdx, scrollOffset = centerOffset)
        }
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
            ChoomIconButton(
                onClick = { showEditDialog = true },
                outlined = tokens.elevation.usesHardShadow
            ) {
                Icon(Icons.Outlined.EditNote, contentDescription = "Edit or import lyrics")
            }
        }

        // Centered reading surface with highlighted playing line & no timestamps
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(nestedScrollConnection),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(
                start = ChoomSpacing.space5,
                end = ChoomSpacing.space5,
                top = 72.dp,
                bottom = 220.dp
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
                                color = tokens.colors.warning,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    itemsIndexed(parsed.lines) { index, line ->
                        val isActive = index == state.activeLyricIndex
                        val lineBg = when {
                            isActive && !tokens.isDark -> tokens.colors.selected
                            isActive && tokens.isDark -> tokens.colors.surfaceAlt
                            else -> Color.Transparent
                        }

                        ChoomCard(
                            backgroundColor = lineBg,
                            borderColor = when {
                                isActive && tokens.isDark -> tokens.colors.actionPrimary
                                isActive && !tokens.isDark -> tokens.colors.border
                                else -> Color.Transparent
                            },
                            emphasized = isActive,
                            onClick = {
                                autoFollowPaused = false
                                userScrollToken = 0
                                onSeekToLine(index)
                            },
                            contentPadding = PaddingValues(
                                horizontal = ChoomSpacing.space4,
                                vertical = ChoomSpacing.space3
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = line.text,
                                style = if (isActive) {
                                    MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                                } else {
                                    MaterialTheme.typography.bodyLarge
                                },
                                color = if (isActive) {
                                    if (tokens.isDark) tokens.colors.actionPrimary else tokens.colors.onSelected
                                } else {
                                    tokens.colors.textSecondary
                                },
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    item {
                        Spacer(modifier = Modifier.height(ChoomSpacing.space4))
                        Text(
                            text = "Tap any line to seek playback.",
                            style = ChoomMonoStyle,
                            color = tokens.colors.textSubtle,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                is ParsedLyrics.Plain -> {
                    itemsIndexed(parsed.lines) { _, line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodyLarge,
                            color = tokens.colors.textPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.height(ChoomSpacing.space4))
                        Text(
                            text = "Unsynchronized lyrics. Add [mm:ss.xx] timestamps in Edit to sync.",
                            style = ChoomMonoStyle,
                            color = tokens.colors.textSubtle,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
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

package com.choom.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material.icons.outlined.Usb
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.choom.app.core.design.components.ChoomArtwork
import com.choom.app.core.design.components.ChoomButton
import com.choom.app.core.design.components.ChoomButtonVariant
import com.choom.app.core.design.components.ChoomCard
import com.choom.app.core.design.components.ChoomEmptyStateCard
import com.choom.app.core.design.components.ChoomFilterChip
import com.choom.app.core.design.components.ChoomTagBadge
import com.choom.app.core.design.components.ChoomTextField
import com.choom.app.core.design.components.ChoomTrackRow
import com.choom.app.core.design.theme.ChoomMonoStyle
import com.choom.app.core.design.theme.ChoomSpacing
import com.choom.app.core.design.theme.ChoomTheme
import com.choom.app.core.model.SourceAvailability
import com.choom.app.core.model.SourceType
import com.choom.app.ui.model.SongSortOption
import com.choom.app.ui.state.ChoomAppUiState

enum class LibrarySection(val label: String) {
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    PLAYLISTS("Playlists"),
    FOLDERS("Folders")
}

@Composable
fun LibraryHubScreen(
    state: ChoomAppUiState,
    selectedSection: LibrarySection,
    onSelectSection: (LibrarySection) -> Unit,
    onPlayTrack: (String) -> Unit,
    onOpenTrackDetails: (String) -> Unit,
    onSortChange: (SongSortOption) -> Unit,
    onToggleFavorites: () -> Unit,
    onCreatePlaylist: (String, String) -> Unit,
    onAddFolderClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.colors.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ChoomSpacing.space4, vertical = ChoomSpacing.space3),
            verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
        ) {
            Text(
                text = selectedSection.label,
                style = MaterialTheme.typography.headlineLarge,
                color = tokens.colors.textPrimary,
                modifier = Modifier.semantics { heading() }
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)) {
                items(LibrarySection.entries) { section ->
                    ChoomFilterChip(
                        label = section.label,
                        selected = section == selectedSection,
                        onClick = { onSelectSection(section) }
                    )
                }
            }
        }

        when (selectedSection) {
            LibrarySection.SONGS -> SongsContent(
                state = state,
                onPlayTrack = onPlayTrack,
                onOpenTrackDetails = onOpenTrackDetails,
                onSortChange = onSortChange,
                onToggleFavorites = onToggleFavorites
            )
            LibrarySection.ALBUMS -> AlbumsContent(
                state = state,
                onAlbumClick = { album ->
                    val firstTrack = state.tracks.firstOrNull { it.album == album.title }
                    if (firstTrack != null) onPlayTrack(firstTrack.id)
                }
            )
            LibrarySection.ARTISTS -> ArtistsContent(
                state = state,
                onArtistClick = { artist ->
                    val firstTrack = state.tracks.firstOrNull { it.artist == artist.name }
                    if (firstTrack != null) onPlayTrack(firstTrack.id)
                }
            )
            LibrarySection.PLAYLISTS -> PlaylistsContent(
                state = state,
                onPlayPlaylist = { playlist ->
                    playlist.trackIds.firstOrNull()?.let(onPlayTrack)
                },
                onCreatePlaylist = onCreatePlaylist
            )
            LibrarySection.FOLDERS -> FoldersContent(
                state = state,
                onAddFolderClick = onAddFolderClick
            )
        }
    }
}

@Composable
private fun SongsContent(
    state: ChoomAppUiState,
    onPlayTrack: (String) -> Unit,
    onOpenTrackDetails: (String) -> Unit,
    onSortChange: (SongSortOption) -> Unit,
    onToggleFavorites: () -> Unit
) {
    val filtered = remember(state.tracks, state.songSort, state.showFavoritesOnly) {
        val base = if (state.showFavoritesOnly) {
            state.tracks.filter { it.isFavorite }
        } else {
            state.tracks
        }
        when (state.songSort) {
            SongSortOption.TITLE -> base.sortedBy { it.title }
            SongSortOption.ARTIST -> base.sortedBy { it.artist }
            SongSortOption.DURATION -> base.sortedByDescending { it.durationMs }
            SongSortOption.RECENT -> base.reversed()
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
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2),
                modifier = Modifier.padding(bottom = ChoomSpacing.space2)
            ) {
                item {
                    ChoomFilterChip(
                        label = "Favorites",
                        selected = state.showFavoritesOnly,
                        onClick = onToggleFavorites
                    )
                }
                items(SongSortOption.entries) { option ->
                    ChoomFilterChip(
                        label = option.label,
                        selected = state.songSort == option,
                        onClick = { onSortChange(option) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                ChoomEmptyStateCard(
                    title = "No matching songs",
                    description = "Clear the favorites filter or scan another music folder.",
                    actionLabel = "Show all songs",
                    onAction = onToggleFavorites
                )
            }
        } else {
            itemsIndexed(filtered, key = { _, item -> item.id }) { index, track ->
                ChoomTrackRow(
                    index = index + 1,
                    title = track.title,
                    artist = track.artist,
                    durationFormatted = track.durationLabel,
                    codecLabel = track.codecLabel,
                    artworkSeed = track.artworkSeed,
                    isPlaying = track.id == state.currentTrackId && state.isPlaying,
                    isUnavailable = track.isUnavailable,
                    onClick = { onPlayTrack(track.id) },
                    onMoreClick = { onOpenTrackDetails(track.id) }
                )
            }
        }
    }
}

@Composable
private fun AlbumsContent(
    state: ChoomAppUiState,
    onAlbumClick: (com.choom.app.ui.model.UiAlbum) -> Unit
) {
    val tokens = ChoomTheme.tokens
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = ChoomSpacing.space4,
            end = ChoomSpacing.space4,
            bottom = 112.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3),
        verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
    ) {
        items(state.albums, key = { it.id }) { album ->
            ChoomCard(onClick = { onAlbumClick(album) }) {
                ChoomArtwork(
                    seed = album.artworkSeed,
                    contentDescription = "${album.title} cover",
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                Text(
                    text = album.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = album.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space1))
                Text(
                    text = "${album.trackCount} tracks · ${album.totalDurationLabel}",
                    style = ChoomMonoStyle,
                    color = tokens.colors.textSubtle
                )
            }
        }
    }
}

@Composable
private fun ArtistsContent(
    state: ChoomAppUiState,
    onArtistClick: (com.choom.app.ui.model.UiArtist) -> Unit
) {
    val tokens = ChoomTheme.tokens
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = ChoomSpacing.space4,
            end = ChoomSpacing.space4,
            bottom = 112.dp
        ),
        verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
    ) {
        items(state.artists, key = { it.id }) { artist ->
            ChoomCard(onClick = { onArtistClick(artist) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChoomArtwork(
                        seed = artist.artworkSeed,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = artist.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = tokens.colors.textPrimary
                        )
                        Text(
                            text = "${artist.albumCount} albums · ${artist.trackCount} tracks",
                            style = ChoomMonoStyle,
                            color = tokens.colors.textSecondary
                        )
                    }
                    ChoomTagBadge(text = "Local")
                }
            }
        }
    }
}

@Composable
private fun PlaylistsContent(
    state: ChoomAppUiState,
    onPlayPlaylist: (com.choom.app.ui.model.UiPlaylist) -> Unit,
    onCreatePlaylist: (String, String) -> Unit
) {
    val tokens = ChoomTheme.tokens
    var showCreateDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = ChoomSpacing.space4,
            end = ChoomSpacing.space4,
            bottom = 112.dp
        ),
        verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
    ) {
        item {
            ChoomButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Text("New playlist")
            }
        }

        items(state.playlists, key = { it.id }) { playlist ->
            ChoomCard(
                emphasized = playlist.id == state.playlists.firstOrNull()?.id,
                onClick = { onPlayPlaylist(playlist) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChoomArtwork(
                        seed = playlist.artworkSeed,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space1)
                    ) {
                        Text(
                            text = playlist.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = tokens.colors.textPrimary
                        )
                        Text(
                            text = playlist.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.colors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${playlist.trackIds.size} tracks",
                            style = ChoomMonoStyle,
                            color = tokens.colors.textSubtle
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showCreateDialog = false }) {
            ChoomCard(
                emphasized = true,
                backgroundColor = tokens.colors.surfaceRaised,
                cornerRadius = tokens.shapes.dialogRadius
            ) {
                Text(
                    text = "Create playlist",
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                ChoomTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Playlist name",
                    placeholder = "Evening Rotation"
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                ChoomTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = "Notes (optional)",
                    placeholder = "Local FLAC selections"
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space4))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
                ) {
                    ChoomButton(
                        onClick = { showCreateDialog = false },
                        variant = ChoomButtonVariant.OUTLINED,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    ChoomButton(
                        onClick = {
                            onCreatePlaylist(name, desc)
                            showCreateDialog = false
                        },
                        enabled = name.isNotBlank(),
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
private fun FoldersContent(
    state: ChoomAppUiState,
    onAddFolderClick: () -> Unit
) {
    val tokens = ChoomTheme.tokens
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = ChoomSpacing.space4,
            end = ChoomSpacing.space4,
            bottom = 112.dp
        ),
        verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
    ) {
        item {
            ChoomButton(
                onClick = onAddFolderClick,
                variant = ChoomButtonVariant.OUTLINED,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Text("Authorize folder (SAF)")
            }
        }

        items(state.folders, key = { it.id }) { folder ->
            val icon = when {
                folder.name.contains("USB", ignoreCase = true) -> Icons.Outlined.Usb
                folder.name.contains("SD", ignoreCase = true) -> Icons.Outlined.SdStorage
                else -> Icons.Outlined.Folder
            }
            val statusLabel = when (folder.availability) {
                SourceAvailability.AVAILABLE -> "Available"
                SourceAvailability.DETACHED -> "Detached"
                SourceAvailability.REVOKED -> "Permission revoked"
                SourceAvailability.PERMISSION_REQUIRED -> "Permission needed"
            }

            ChoomCard(
                borderColor = if (folder.availability != SourceAvailability.AVAILABLE) {
                    tokens.colors.warning
                } else {
                    null
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (folder.availability == SourceAvailability.AVAILABLE) {
                            tokens.colors.textPrimary
                        } else {
                            tokens.colors.warning
                        }
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space1)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            ChoomTagBadge(
                                text = statusLabel,
                                highlighted = folder.availability == SourceAvailability.AVAILABLE
                            )
                        }
                        Text(
                            text = folder.path,
                            style = ChoomMonoStyle,
                            color = tokens.colors.textSubtle
                        )
                        Text(
                            text = "${folder.trackCount} indexed tracks · ${if (folder.sourceType == SourceType.MEDIA_STORE) "MediaStore" else "SAF Tree"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.colors.textSecondary
                        )
                        if (folder.note != null) {
                            Text(
                                text = folder.note,
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.colors.warning
                            )
                        }
                    }
                }
            }
        }
    }
}

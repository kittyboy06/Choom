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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.choom.app.core.design.components.ChoomConfirmDialog
import com.choom.app.core.design.components.ChoomEmptyStateCard
import com.choom.app.core.design.components.ChoomFilterChip
import com.choom.app.core.design.components.ChoomIconButton
import com.choom.app.core.design.components.ChoomTagBadge
import com.choom.app.core.design.components.ChoomTextField
import com.choom.app.core.design.components.ChoomTrackRow
import com.choom.app.core.design.theme.ChoomMonoStyle
import com.choom.app.core.design.theme.ChoomSpacing
import com.choom.app.core.design.theme.ChoomTheme
import com.choom.app.core.model.SourceAvailability
import com.choom.app.core.model.SourceType
import com.choom.app.ui.model.ArtistParser
import com.choom.app.ui.model.SongSortOption
import com.choom.app.ui.model.UiAlbum
import com.choom.app.ui.model.UiArtist
import com.choom.app.ui.model.UiPlaylist
import com.choom.app.ui.model.UiStorageFolder
import com.choom.app.ui.state.ChoomAppUiState

enum class LibrarySection(val label: String) {
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    PLAYLISTS("Playlists"),
    FOLDERS("Folders")
}

enum class BrowseTab(val label: String) {
    ALBUMS("Albums"),
    ARTISTS("Artists")
}

private enum class DetailKind {
    NONE,
    ALBUM,
    ARTIST,
    PLAYLIST,
    ALL_SONGS
}

@Composable
fun BrowseScreen(
    state: ChoomAppUiState,
    onPlayTrack: (String) -> Unit,
    onOpenTrackDetails: (String) -> Unit,
    onPlayAlbum: (String, Boolean) -> Unit = { _, _ -> },
    onPlayArtist: (String, Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens
    var selectedTab by rememberSaveable { mutableStateOf(BrowseTab.ALBUMS) }
    var detailKind by rememberSaveable { mutableStateOf(DetailKind.NONE) }
    var detailKey by rememberSaveable { mutableStateOf("") }

    if (detailKind == DetailKind.ALBUM && detailKey.isNotEmpty()) {
        val album = state.albums.firstOrNull { it.title == detailKey }
        if (album != null) {
            AlbumDetailView(
                state = state,
                album = album,
                onBack = { detailKind = DetailKind.NONE },
                onPlayAlbum = { shuffle -> onPlayAlbum(album.title, shuffle) },
                onPlayTrack = onPlayTrack,
                onOpenTrackDetails = onOpenTrackDetails,
                modifier = modifier
            )
            return
        }
    } else if (detailKind == DetailKind.ARTIST && detailKey.isNotEmpty()) {
        val artist = state.artists.firstOrNull { it.name == detailKey }
        if (artist != null) {
            ArtistDetailView(
                state = state,
                artist = artist,
                onBack = { detailKind = DetailKind.NONE },
                onPlayArtist = { shuffle -> onPlayArtist(artist.name, shuffle) },
                onOpenAlbum = { albumTitle ->
                    detailKind = DetailKind.ALBUM
                    detailKey = albumTitle
                },
                onPlayTrack = onPlayTrack,
                onOpenTrackDetails = onOpenTrackDetails,
                modifier = modifier
            )
            return
        }
    }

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
                text = selectedTab.label,
                style = MaterialTheme.typography.headlineLarge,
                color = tokens.colors.textPrimary,
                modifier = Modifier.semantics { heading() }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
            ) {
                BrowseTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    ChoomButton(
                        onClick = {
                            detailKind = DetailKind.NONE
                            selectedTab = tab
                        },
                        variant = if (isSelected) ChoomButtonVariant.PRIMARY else ChoomButtonVariant.OUTLINED,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(tab.label)
                    }
                }
            }
        }

        when (selectedTab) {
            BrowseTab.ALBUMS -> AlbumsContent(
                state = state,
                onAlbumClick = { album ->
                    detailKey = album.title
                    detailKind = DetailKind.ALBUM
                }
            )
            BrowseTab.ARTISTS -> ArtistsContent(
                state = state,
                onArtistClick = { artist ->
                    detailKey = artist.name
                    detailKind = DetailKind.ARTIST
                }
            )
        }
    }
}

@Composable
fun PlaylistsScreen(
    state: ChoomAppUiState,
    onPlayTrack: (String) -> Unit,
    onOpenTrackDetails: (String) -> Unit,
    onSortChange: (SongSortOption) -> Unit,
    onToggleFavoritesFilter: () -> Unit,
    onPlayAllSongs: (Boolean) -> Unit,
    onPlayFavoriteSongs: (Boolean) -> Unit,
    onCreatePlaylist: (String, String) -> Unit,
    onPlayPlaylist: (String, Boolean) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onRenamePlaylist: (String, String, String) -> Unit,
    onRemovePlaylistEntry: (String, String) -> Unit,
    onMovePlaylistEntry: (String, Int, Int) -> Unit,
    onAppendPlaylist: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens
    var detailKind by rememberSaveable { mutableStateOf(DetailKind.NONE) }
    var detailKey by rememberSaveable { mutableStateOf("") }

    if (detailKind == DetailKind.ALL_SONGS) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(tokens.colors.background)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ChoomSpacing.space4, vertical = ChoomSpacing.space3),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
            ) {
                ChoomIconButton(
                    onClick = { detailKind = DetailKind.NONE },
                    outlined = tokens.elevation.usesHardShadow
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to playlists")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.showFavoritesOnly) "Favorite songs" else "All songs",
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.colors.textPrimary,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "${state.tracks.size} indexed tracks",
                        style = ChoomMonoStyle,
                        color = tokens.colors.textSecondary
                    )
                }
                ChoomIconButton(
                    onClick = { onPlayAllSongs(true) },
                    outlined = tokens.elevation.usesHardShadow
                ) {
                    Icon(Icons.Outlined.Shuffle, contentDescription = "Shuffle all songs")
                }
            }
            SongsContent(
                state = state,
                onPlayTrack = onPlayTrack,
                onOpenTrackDetails = onOpenTrackDetails,
                onSortChange = onSortChange,
                onToggleFavorites = onToggleFavoritesFilter
            )
        }
        return
    }

    if (detailKind == DetailKind.PLAYLIST && detailKey.isNotEmpty()) {
        val playlist = state.playlists.firstOrNull { it.id == detailKey }
        if (playlist != null) {
            PlaylistDetailView(
                state = state,
                playlist = playlist,
                onBack = { detailKind = DetailKind.NONE },
                onPlayPlaylist = { shuffle -> onPlayPlaylist(playlist.id, shuffle) },
                onRenamePlaylist = { name, desc -> onRenamePlaylist(playlist.id, name, desc) },
                onRemoveEntry = { entryId -> onRemovePlaylistEntry(playlist.id, entryId) },
                onMoveEntry = { from, to -> onMovePlaylistEntry(playlist.id, from, to) },
                onAppendToQueue = { onAppendPlaylist(playlist.id) },
                onPlayTrack = onPlayTrack,
                onOpenTrackDetails = onOpenTrackDetails,
                modifier = modifier
            )
            return
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.colors.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ChoomSpacing.space4, vertical = ChoomSpacing.space3),
            verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space1)
        ) {
            Text(
                text = "Playlists",
                style = MaterialTheme.typography.headlineLarge,
                color = tokens.colors.textPrimary,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = "All songs, favorites, and personal playlists.",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.colors.textSecondary
            )
        }

        PlaylistsContent(
            state = state,
            onOpenAllSongs = { detailKind = DetailKind.ALL_SONGS },
            onPlayAllSongs = onPlayAllSongs,
            onPlayFavoriteSongs = onPlayFavoriteSongs,
            onOpenPlaylist = { playlist ->
                detailKey = playlist.id
                detailKind = DetailKind.PLAYLIST
            },
            onPlayPlaylist = { playlist, shuffle ->
                onPlayPlaylist(playlist.id, shuffle)
            },
            onCreatePlaylist = onCreatePlaylist,
            onDeletePlaylist = onDeletePlaylist
        )
    }
}

@Composable
fun FoldersScreen(
    state: ChoomAppUiState,
    onBack: () -> Unit,
    onAddFolderClick: () -> Unit,
    onRemoveFolderSource: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.colors.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ChoomSpacing.space4, vertical = ChoomSpacing.space3),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
        ) {
            ChoomIconButton(onClick = onBack, outlined = tokens.elevation.usesHardShadow) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Folders",
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.colors.textPrimary,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "${state.folders.size} storage sources",
                    style = ChoomMonoStyle,
                    color = tokens.colors.textSecondary
                )
            }
        }
        FoldersContent(
            state = state,
            onAddFolderClick = onAddFolderClick,
            onRemoveFolderSource = onRemoveFolderSource
        )
    }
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
    onPlayPlaylist: (String, Boolean) -> Unit = { _, _ -> },
    onDeletePlaylist: (String) -> Unit = {},
    onAddFolderClick: () -> Unit,
    onPlayAlbum: (String, Boolean) -> Unit = { _, _ -> },
    onPlayArtist: (String, Boolean) -> Unit = { _, _ -> },
    onRenamePlaylist: (String, String, String) -> Unit = { _, _, _ -> },
    onRemovePlaylistEntry: (String, String) -> Unit = { _, _ -> },
    onMovePlaylistEntry: (String, Int, Int) -> Unit = { _, _, _ -> },
    onAppendPlaylist: (String) -> Unit = {},
    onRemoveFolderSource: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens
    var detailKind by rememberSaveable { mutableStateOf(DetailKind.NONE) }
    var detailKey by rememberSaveable { mutableStateOf("") }

    if (detailKind != DetailKind.NONE && detailKey.isNotEmpty()) {
        when (detailKind) {
            DetailKind.ALBUM -> {
                val album = state.albums.firstOrNull { it.title == detailKey }
                if (album != null) {
                    AlbumDetailView(
                        state = state,
                        album = album,
                        onBack = { detailKind = DetailKind.NONE },
                        onPlayAlbum = { shuffle -> onPlayAlbum(album.title, shuffle) },
                        onPlayTrack = onPlayTrack,
                        onOpenTrackDetails = onOpenTrackDetails,
                        modifier = modifier
                    )
                    return
                }
            }
            DetailKind.ARTIST -> {
                val artist = state.artists.firstOrNull { it.name == detailKey }
                if (artist != null) {
                    ArtistDetailView(
                        state = state,
                        artist = artist,
                        onBack = { detailKind = DetailKind.NONE },
                        onPlayArtist = { shuffle -> onPlayArtist(artist.name, shuffle) },
                        onOpenAlbum = { albumTitle ->
                            detailKind = DetailKind.ALBUM
                            detailKey = albumTitle
                        },
                        onPlayTrack = onPlayTrack,
                        onOpenTrackDetails = onOpenTrackDetails,
                        modifier = modifier
                    )
                    return
                }
            }
            DetailKind.PLAYLIST -> {
                val playlist = state.playlists.firstOrNull { it.id == detailKey }
                if (playlist != null) {
                    PlaylistDetailView(
                        state = state,
                        playlist = playlist,
                        onBack = { detailKind = DetailKind.NONE },
                        onPlayPlaylist = { shuffle -> onPlayPlaylist(playlist.id, shuffle) },
                        onRenamePlaylist = { name, desc -> onRenamePlaylist(playlist.id, name, desc) },
                        onRemoveEntry = { entryId -> onRemovePlaylistEntry(playlist.id, entryId) },
                        onMoveEntry = { from, to -> onMovePlaylistEntry(playlist.id, from, to) },
                        onAppendToQueue = { onAppendPlaylist(playlist.id) },
                        onPlayTrack = onPlayTrack,
                        onOpenTrackDetails = onOpenTrackDetails,
                        modifier = modifier
                    )
                    return
                }
            }
            DetailKind.ALL_SONGS, DetailKind.NONE -> Unit
        }
    }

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
                        onClick = {
                            detailKind = DetailKind.NONE
                            onSelectSection(section)
                        }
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
                    detailKey = album.title
                    detailKind = DetailKind.ALBUM
                }
            )
            LibrarySection.ARTISTS -> ArtistsContent(
                state = state,
                onArtistClick = { artist ->
                    detailKey = artist.name
                    detailKind = DetailKind.ARTIST
                }
            )
            LibrarySection.PLAYLISTS -> PlaylistsContent(
                state = state,
                onOpenAllSongs = { detailKind = DetailKind.ALL_SONGS },
                onPlayAllSongs = {},
                onPlayFavoriteSongs = {},
                onOpenPlaylist = { playlist ->
                    detailKey = playlist.id
                    detailKind = DetailKind.PLAYLIST
                },
                onPlayPlaylist = { playlist, shuffle ->
                    onPlayPlaylist(playlist.id, shuffle)
                },
                onCreatePlaylist = onCreatePlaylist,
                onDeletePlaylist = onDeletePlaylist
            )
            LibrarySection.FOLDERS -> FoldersContent(
                state = state,
                onAddFolderClick = onAddFolderClick,
                onRemoveFolderSource = onRemoveFolderSource
            )
        }
    }
}

@Composable
private fun AlbumDetailView(
    state: ChoomAppUiState,
    album: UiAlbum,
    onBack: () -> Unit,
    onPlayAlbum: (Boolean) -> Unit,
    onPlayTrack: (String) -> Unit,
    onOpenTrackDetails: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens
    val albumTracks = remember(state.tracks, album.title) {
        state.tracks.filter { it.album == album.title }.sortedBy { it.trackNumber }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.colors.background),
        contentPadding = PaddingValues(start = ChoomSpacing.space4, end = ChoomSpacing.space4, top = ChoomSpacing.space3, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
            ) {
                ChoomIconButton(onClick = onBack, outlined = tokens.elevation.usesHardShadow) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to albums")
                }
                Text(
                    text = album.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
            }
        }
        item {
            ChoomCard(emphasized = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space4),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChoomArtwork(
                        seed = album.artworkSeed,
                        artworkUri = album.artworkUri,
                        contentDescription = "${album.title} cover",
                        emphasized = true,
                        modifier = Modifier.size(100.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space1)
                    ) {
                        Text(album.artist, style = MaterialTheme.typography.titleMedium, color = tokens.colors.textPrimary)
                        Text(
                            text = buildString {
                                if (album.year > 0) append("${album.year} · ")
                                append("${albumTracks.size} tracks · ${album.totalDurationLabel}")
                            },
                            style = ChoomMonoStyle,
                            color = tokens.colors.textSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
                ) {
                    ChoomButton(onClick = { onPlayAlbum(false) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Text("Play all")
                    }
                    ChoomButton(
                        onClick = { onPlayAlbum(true) },
                        variant = ChoomButtonVariant.OUTLINED,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Shuffle, contentDescription = null)
                        Text("Shuffle")
                    }
                }
            }
        }
        itemsIndexed(albumTracks, key = { _, t -> t.id }) { idx, track ->
            ChoomTrackRow(
                index = track.trackNumber.takeIf { it > 0 } ?: (idx + 1),
                title = track.title,
                artist = track.artist,
                durationFormatted = track.durationLabel,
                codecLabel = track.codecLabel,
                artworkSeed = track.artworkSeed,
                artworkUri = track.artworkUri,
                isPlaying = track.id == state.currentTrackId && state.isPlaying,
                isUnavailable = track.isUnavailable,
                onClick = { onPlayTrack(track.id) },
                onMoreClick = { onOpenTrackDetails(track.id) }
            )
        }
    }
}

@Composable
private fun ArtistDetailView(
    state: ChoomAppUiState,
    artist: UiArtist,
    onBack: () -> Unit,
    onPlayArtist: (Boolean) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onPlayTrack: (String) -> Unit,
    onOpenTrackDetails: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens
    val artistTracks = remember(state.tracks, artist.name) {
        state.tracks.filter { track ->
            ArtistParser.splitArtists(track.artist).any { it.equals(artist.name, ignoreCase = true) }
        }
    }
    val artistAlbums = remember(state.albums, artistTracks) {
        val albumNames = artistTracks.map { it.album }.toSet()
        state.albums.filter { it.title in albumNames }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.colors.background),
        contentPadding = PaddingValues(start = ChoomSpacing.space4, end = ChoomSpacing.space4, top = ChoomSpacing.space3, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
            ) {
                ChoomIconButton(onClick = onBack, outlined = tokens.elevation.usesHardShadow) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to artists")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = artist.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.colors.textPrimary,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "${artistAlbums.size} albums · ${artistTracks.size} tracks",
                        style = ChoomMonoStyle,
                        color = tokens.colors.textSecondary
                    )
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
            ) {
                ChoomButton(onClick = { onPlayArtist(false) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Text("Play all")
                }
                ChoomButton(
                    onClick = { onPlayArtist(true) },
                    variant = ChoomButtonVariant.OUTLINED,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Shuffle, contentDescription = null)
                    Text("Shuffle")
                }
            }
        }
        if (artistAlbums.isNotEmpty()) {
            item {
                Text("Albums", style = MaterialTheme.typography.titleMedium, color = tokens.colors.textSecondary)
                Spacer(modifier = Modifier.height(ChoomSpacing.space2))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)) {
                    items(artistAlbums, key = { it.id }) { album ->
                        ChoomCard(onClick = { onOpenAlbum(album.title) }, modifier = Modifier.size(width = 160.dp, height = 210.dp)) {
                            ChoomArtwork(
                                seed = album.artworkSeed,
                                artworkUri = album.artworkUri,
                                contentDescription = album.title,
                                modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                            )
                            Spacer(modifier = Modifier.height(ChoomSpacing.space2))
                            Text(
                                text = album.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = tokens.colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        item {
            Text("Tracks", style = MaterialTheme.typography.titleMedium, color = tokens.colors.textSecondary)
        }
        itemsIndexed(artistTracks, key = { _, t -> t.id }) { idx, track ->
            ChoomTrackRow(
                index = idx + 1,
                title = track.title,
                artist = track.album,
                durationFormatted = track.durationLabel,
                codecLabel = track.codecLabel,
                artworkSeed = track.artworkSeed,
                artworkUri = track.artworkUri,
                isPlaying = track.id == state.currentTrackId && state.isPlaying,
                isUnavailable = track.isUnavailable,
                onClick = { onPlayTrack(track.id) },
                onMoreClick = { onOpenTrackDetails(track.id) }
            )
        }
    }
}

@Composable
private fun PlaylistDetailView(
    state: ChoomAppUiState,
    playlist: UiPlaylist,
    onBack: () -> Unit,
    onPlayPlaylist: (Boolean) -> Unit,
    onRenamePlaylist: (String, String) -> Unit,
    onRemoveEntry: (String) -> Unit,
    onMoveEntry: (Int, Int) -> Unit,
    onAppendToQueue: () -> Unit,
    onPlayTrack: (String) -> Unit,
    onOpenTrackDetails: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens
    var showRenameDialog by remember { mutableStateOf(false) }
    val tracksById = remember(state.tracks) { state.tracks.associateBy { it.id } }
    val resolvedEntries = remember(playlist.entryIds, playlist.trackIds, tracksById) {
        if (playlist.entryIds.isNotEmpty()) {
            playlist.entryIds.mapNotNull { (entryId, trackId) ->
                tracksById[trackId]?.let { entryId to it }
            }
        } else {
            playlist.trackIds.mapIndexedNotNull { idx, tid ->
                tracksById[tid]?.let { "row-$idx-$tid" to it }
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.colors.background),
        contentPadding = PaddingValues(start = ChoomSpacing.space4, end = ChoomSpacing.space4, top = ChoomSpacing.space3, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
            ) {
                ChoomIconButton(onClick = onBack, outlined = tokens.elevation.usesHardShadow) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to playlists")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = playlist.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.colors.textPrimary,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "${playlist.trackIds.size} tracks · ${playlist.description}",
                        style = ChoomMonoStyle,
                        color = tokens.colors.textSecondary
                    )
                }
                ChoomIconButton(onClick = { showRenameDialog = true }, outlined = tokens.elevation.usesHardShadow) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Rename playlist")
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
                ) {
                    ChoomButton(
                        onClick = { onPlayPlaylist(false) },
                        enabled = resolvedEntries.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Text("Play all")
                    }
                    ChoomButton(
                        onClick = { onPlayPlaylist(true) },
                        enabled = resolvedEntries.isNotEmpty(),
                        variant = ChoomButtonVariant.OUTLINED,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Shuffle, contentDescription = null)
                        Text("Shuffle")
                    }
                }
                ChoomButton(
                    onClick = onAppendToQueue,
                    enabled = resolvedEntries.isNotEmpty(),
                    variant = ChoomButtonVariant.SECONDARY,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Outlined.PlaylistPlay, contentDescription = null)
                    Text("Append playlist to queue")
                }
            }
        }
        if (resolvedEntries.isEmpty()) {
            item {
                ChoomEmptyStateCard(
                    title = "Playlist is empty",
                    description = "Use the track action menu (three dots) on any song to add tracks to this playlist."
                )
            }
        } else {
            itemsIndexed(resolvedEntries, key = { _, pair -> pair.first }) { idx, (entryId, track) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChoomTrackRow(
                        index = idx + 1,
                        title = track.title,
                        artist = track.artist,
                        durationFormatted = track.durationLabel,
                        codecLabel = track.codecLabel,
                        artworkSeed = track.artworkSeed,
                        artworkUri = track.artworkUri,
                        isPlaying = track.id == state.currentTrackId && state.isPlaying,
                        isUnavailable = track.isUnavailable,
                        onClick = { onPlayTrack(track.id) },
                        onMoreClick = { onOpenTrackDetails(track.id) },
                        modifier = Modifier.weight(1f)
                    )
                    if (playlist.entryIds.isNotEmpty()) {
                        ChoomIconButton(
                            onClick = { onMoveEntry(idx, idx - 1) },
                            enabled = idx > 0
                        ) {
                            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Move up")
                        }
                        ChoomIconButton(
                            onClick = { onMoveEntry(idx, idx + 1) },
                            enabled = idx < resolvedEntries.lastIndex
                        ) {
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Move down")
                        }
                        ChoomIconButton(onClick = { onRemoveEntry(entryId) }) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = "Remove ${track.title} from ${playlist.name}",
                                tint = tokens.colors.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRenameDialog) {
        var name by remember(playlist.name) { mutableStateOf(playlist.name) }
        var desc by remember(playlist.description) { mutableStateOf(playlist.description) }
        Dialog(onDismissRequest = { showRenameDialog = false }) {
            ChoomCard(
                emphasized = true,
                backgroundColor = tokens.colors.surfaceRaised,
                cornerRadius = tokens.shapes.dialogRadius
            ) {
                Text("Rename playlist", style = MaterialTheme.typography.headlineMedium, color = tokens.colors.textPrimary)
                Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                ChoomTextField(value = name, onValueChange = { name = it }, label = "Playlist name")
                Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                ChoomTextField(value = desc, onValueChange = { desc = it }, label = "Description")
                Spacer(modifier = Modifier.height(ChoomSpacing.space4))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
                ) {
                    ChoomButton(onClick = { showRenameDialog = false }, variant = ChoomButtonVariant.OUTLINED, modifier = Modifier.weight(1f)) {
                        Text("Cancel")
                    }
                    ChoomButton(
                        onClick = {
                            onRenamePlaylist(name, desc)
                            showRenameDialog = false
                        },
                        enabled = name.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save")
                    }
                }
            }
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
                    artworkUri = track.artworkUri,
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
    onAlbumClick: (UiAlbum) -> Unit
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
                    artworkUri = album.artworkUri,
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
    onArtistClick: (UiArtist) -> Unit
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
                        artworkUri = artist.artworkUri,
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
    onOpenAllSongs: () -> Unit,
    onPlayAllSongs: (Boolean) -> Unit,
    onPlayFavoriteSongs: (Boolean) -> Unit,
    onOpenPlaylist: (UiPlaylist) -> Unit,
    onPlayPlaylist: (UiPlaylist, Boolean) -> Unit,
    onCreatePlaylist: (String, String) -> Unit,
    onDeletePlaylist: (String) -> Unit
) {
    val tokens = ChoomTheme.tokens
    var showCreateDialog by remember { mutableStateOf(false) }
    var playlistPendingDelete by remember { mutableStateOf<UiPlaylist?>(null) }
    val favCount = remember(state.tracks) { state.tracks.count { it.isFavorite } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = ChoomSpacing.space4,
            end = ChoomSpacing.space4,
            bottom = 112.dp
        ),
        verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
    ) {
        // All Songs & Favorites built-in options inside Playlists tab
        item {
            ChoomCard(
                emphasized = true,
                onClick = onOpenAllSongs
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "All Songs",
                            style = MaterialTheme.typography.titleLarge,
                            color = tokens.colors.textPrimary
                        )
                        Text(
                            text = "${state.tracks.size} tracks · Browse, sort, and play entire library",
                            style = ChoomMonoStyle,
                            color = tokens.colors.textSecondary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space1)) {
                        ChoomIconButton(onClick = { onPlayAllSongs(false) }, enabled = state.tracks.isNotEmpty()) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Play all songs")
                        }
                        ChoomIconButton(onClick = { onPlayAllSongs(true) }, enabled = state.tracks.isNotEmpty()) {
                            Icon(Icons.Outlined.Shuffle, contentDescription = "Shuffle all songs")
                        }
                    }
                }
            }
        }

        if (favCount > 0) {
            item {
                ChoomCard(onClick = { onPlayFavoriteSongs(false) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Favorites",
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.colors.textPrimary
                            )
                            Text(
                                text = "$favCount loved tracks",
                                style = ChoomMonoStyle,
                                color = tokens.colors.textSecondary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space1)) {
                            ChoomIconButton(onClick = { onPlayFavoriteSongs(false) }) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Play favorites")
                            }
                            ChoomIconButton(onClick = { onPlayFavoriteSongs(true) }) {
                                Icon(Icons.Outlined.Shuffle, contentDescription = "Shuffle favorites")
                            }
                        }
                    }
                }
            }
        }

        item {
            ChoomButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Text("New playlist")
            }
        }

        if (state.playlists.isEmpty()) {
            item {
                ChoomEmptyStateCard(
                    title = "No playlists yet",
                    description = "Create a local playlist to organize tracks across folders without altering your files."
                )
            }
        }

        items(state.playlists, key = { it.id }) { playlist ->
            ChoomCard(
                emphasized = playlist.id == state.playlists.firstOrNull()?.id,
                onClick = { onOpenPlaylist(playlist) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChoomArtwork(
                        seed = playlist.artworkSeed,
                        artworkUri = playlist.artworkUri,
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
                    ChoomIconButton(onClick = { onPlayPlaylist(playlist, true) }) {
                        Icon(Icons.Outlined.Shuffle, contentDescription = "Shuffle play ${playlist.name}")
                    }
                    ChoomIconButton(onClick = { playlistPendingDelete = playlist }) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete ${playlist.name}",
                            tint = tokens.colors.error
                        )
                    }
                }
            }
        }
    }

    playlistPendingDelete?.let { target ->
        ChoomConfirmDialog(
            title = "Delete \"${target.name}\"?",
            body = "Only the playlist is deleted. Audio files and your library remain intact.",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                onDeletePlaylist(target.id)
                playlistPendingDelete = null
            },
            onDismiss = { playlistPendingDelete = null }
        )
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
    onAddFolderClick: () -> Unit,
    onRemoveFolderSource: (String) -> Unit
) {
    val tokens = ChoomTheme.tokens
    var folderPendingRemove by remember { mutableStateOf<UiStorageFolder?>(null) }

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
                    if (folder.sourceType == SourceType.SAF_TREE) {
                        ChoomIconButton(onClick = { folderPendingRemove = folder }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Remove ${folder.name} source",
                                tint = tokens.colors.error
                            )
                        }
                    }
                }
            }
        }
    }

    folderPendingRemove?.let { folder ->
        ChoomConfirmDialog(
            title = "Remove \"${folder.name}\" from library?",
            body = "CHOOM will stop indexing this folder and mark orphaned tracks missing. Playlists, stats, and your actual audio files are never deleted.",
            confirmLabel = "Remove folder",
            isDestructive = true,
            onConfirm = {
                onRemoveFolderSource(folder.id)
                folderPendingRemove = null
            },
            onDismiss = { folderPendingRemove = null }
        )
    }
}

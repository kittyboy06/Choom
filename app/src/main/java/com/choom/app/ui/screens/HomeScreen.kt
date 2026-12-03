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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.choom.app.core.design.components.ChoomArtwork
import com.choom.app.core.design.components.ChoomButton
import com.choom.app.core.design.components.ChoomCard
import com.choom.app.core.design.components.ChoomEmptyStateCard
import com.choom.app.core.design.components.ChoomFilterChip
import com.choom.app.core.design.components.ChoomIconButton
import com.choom.app.core.design.components.ChoomScanProgressCard
import com.choom.app.core.design.components.ChoomTagBadge
import com.choom.app.core.design.components.ChoomTrackRow
import com.choom.app.core.design.theme.ChoomMonoStyle
import com.choom.app.core.design.theme.ChoomSpacing
import com.choom.app.core.design.theme.ChoomTheme
import com.choom.app.ui.state.ChoomAppUiState

enum class HomeCategoryTab(val label: String) {
    HOME("Home"),
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    PLAYLISTS("Playlists"),
    FOLDERS("Folders")
}

@Composable
fun HomeScreen(
    state: ChoomAppUiState,
    onCategorySelected: (HomeCategoryTab) -> Unit,
    onPlayTrack: (String) -> Unit,
    onOpenTrackDetails: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleScan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens
    val featuredAlbum = state.albums.firstOrNull()
    val recentTracks = if (state.recentTrackIds.isNotEmpty()) {
        val byId = state.tracks.associateBy { it.id }
        val ordered = state.recentTrackIds.mapNotNull { byId[it] }
        (ordered + state.tracks.filterNot { it.id in state.recentTrackIds }).take(5)
    } else {
        state.tracks.take(5)
    }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "CHOOM",
                        style = MaterialTheme.typography.headlineLarge,
                        color = tokens.colors.textPrimary,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "${state.tracks.size} local tracks indexed",
                        style = ChoomMonoStyle,
                        color = tokens.colors.textSecondary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space1)) {
                    ChoomIconButton(
                        onClick = onOpenSearch,
                        outlined = tokens.elevation.usesHardShadow
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = "Search library")
                    }
                    ChoomIconButton(
                        onClick = onOpenSettings,
                        outlined = tokens.elevation.usesHardShadow
                    ) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Open settings")
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)) {
                items(HomeCategoryTab.entries) { tab ->
                    ChoomFilterChip(
                        label = tab.label,
                        selected = tab == HomeCategoryTab.HOME,
                        onClick = { onCategorySelected(tab) }
                    )
                }
            }
        }

        if (featuredAlbum != null && state.tracks.isNotEmpty()) {
            item {
                ChoomCard(
                    emphasized = true,
                    backgroundColor = tokens.colors.surface
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space4),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChoomArtwork(
                            seed = featuredAlbum.artworkSeed,
                            artworkUri = featuredAlbum.artworkUri,
                            contentDescription = "${featuredAlbum.title} cover art",
                            emphasized = true,
                            showAmbientBackdrop = state.artworkAmbienceEnabled,
                            modifier = Modifier.size(104.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space1)
                        ) {
                            ChoomTagBadge(
                                text = "Recent release",
                                highlighted = true
                            )
                            Text(
                                text = featuredAlbum.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = tokens.colors.textPrimary
                            )
                            Text(
                                text = "${featuredAlbum.artist} · ${featuredAlbum.trackCount} tracks",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.colors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(ChoomSpacing.space1))
                            ChoomButton(onClick = { onPlayTrack(state.tracks.first().id) }) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Text("Play album")
                            }
                        }
                    }
                }
            }
        }

        if (state.scanStatus.isScanning) {
            item {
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

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recently played",
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.colors.textPrimary,
                    modifier = Modifier.semantics { heading() }
                )
                ChoomFilterChip(
                    label = "All songs",
                    selected = false,
                    onClick = { onCategorySelected(HomeCategoryTab.SONGS) }
                )
            }
        }

        if (recentTracks.isEmpty()) {
            item {
                ChoomEmptyStateCard(
                    title = "No local tracks indexed yet",
                    description = "Grant audio permission in Settings or add a music folder under Folders to scan your device.",
                    actionLabel = "Scan library",
                    onAction = onToggleScan
                )
            }
        } else {
            itemsIndexed(recentTracks, key = { _, item -> item.id }) { index, track ->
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

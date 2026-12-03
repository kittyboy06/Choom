package com.choom.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.choom.app.core.design.components.ChoomCard
import com.choom.app.core.design.components.ChoomEmptyStateCard
import com.choom.app.core.design.components.ChoomFilterChip
import com.choom.app.core.design.components.ChoomIconButton
import com.choom.app.core.design.components.ChoomTextField
import com.choom.app.core.design.components.ChoomTrackRow
import com.choom.app.core.design.theme.ChoomMonoStyle
import com.choom.app.core.design.theme.ChoomSpacing
import com.choom.app.core.design.theme.ChoomTheme
import com.choom.app.ui.model.SearchCategory
import com.choom.app.ui.state.ChoomAppUiState

@Composable
fun SearchScreen(
    state: ChoomAppUiState,
    onQueryChange: (String) -> Unit,
    onCategoryChange: (SearchCategory) -> Unit,
    onPlayTrack: (String) -> Unit,
    onOpenTrackDetails: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens
    val query = state.searchQuery.trim()

    val matchingTracks = remember(query, state.tracks, state.searchCategory) {
        if (state.searchCategory != SearchCategory.ALL && state.searchCategory != SearchCategory.SONGS) {
            emptyList()
        } else if (query.isEmpty()) {
            emptyList()
        } else {
            state.tracks.filter {
                it.title.contains(query, ignoreCase = true) ||
                    it.artist.contains(query, ignoreCase = true) ||
                    it.album.contains(query, ignoreCase = true) ||
                    it.codecLabel.contains(query, ignoreCase = true)
            }
        }
    }

    val matchingAlbums = remember(query, state.albums, state.searchCategory) {
        if (state.searchCategory != SearchCategory.ALL && state.searchCategory != SearchCategory.ALBUMS) {
            emptyList()
        } else if (query.isEmpty()) {
            emptyList()
        } else {
            state.albums.filter {
                it.title.contains(query, ignoreCase = true) ||
                    it.artist.contains(query, ignoreCase = true)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.colors.background)
            .padding(horizontal = ChoomSpacing.space4, vertical = ChoomSpacing.space3),
        verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
    ) {
        Text(
            text = "Search",
            style = MaterialTheme.typography.headlineLarge,
            color = tokens.colors.textPrimary,
            modifier = Modifier.semantics { heading() }
        )

        ChoomTextField(
            value = state.searchQuery,
            onValueChange = onQueryChange,
            placeholder = "Search songs, albums, artists, or codecs",
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = tokens.colors.textSecondary
                )
            },
            trailingIcon = if (state.searchQuery.isNotEmpty()) {
                {
                    ChoomIconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                    }
                }
            } else {
                null
            }
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)) {
            items(SearchCategory.entries) { category ->
                ChoomFilterChip(
                    label = category.label,
                    selected = category == state.searchCategory,
                    onClick = { onCategoryChange(category) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
        ) {
            if (query.isEmpty()) {
                item {
                    Text(
                        text = "Recent queries",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.colors.textSecondary
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)) {
                        items(state.recentSearches) { term ->
                            ChoomFilterChip(
                                label = term,
                                selected = false,
                                onClick = { onQueryChange(term) }
                            )
                        }
                    }
                }
            } else if (matchingTracks.isEmpty() && matchingAlbums.isEmpty()) {
                item {
                    ChoomEmptyStateCard(
                        title = "No results for \"$query\"",
                        description = "Try another title, artist name, or format filter like FLAC or MP3.",
                        actionLabel = "Clear query",
                        onAction = { onQueryChange("") }
                    )
                }
            } else {
                if (matchingAlbums.isNotEmpty()) {
                    item {
                        Text(
                            text = "Albums",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.colors.textSecondary
                        )
                    }
                    items(matchingAlbums, key = { it.id }) { album ->
                        ChoomCard {
                            Text(
                                text = album.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.colors.textPrimary
                            )
                            Text(
                                text = "${album.artist} · ${album.trackCount} tracks",
                                style = ChoomMonoStyle,
                                color = tokens.colors.textSecondary
                            )
                        }
                    }
                }

                if (matchingTracks.isNotEmpty()) {
                    item {
                        Text(
                            text = "Tracks",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.colors.textSecondary
                        )
                    }
                    itemsIndexed(matchingTracks, key = { _, item -> item.id }) { index, track ->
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
    }
}

package com.choom.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.choom.app.core.design.components.ChoomButton
import com.choom.app.core.design.components.ChoomButtonVariant
import com.choom.app.core.design.components.ChoomCard
import com.choom.app.core.design.components.ChoomEmptyStateCard
import com.choom.app.core.design.components.ChoomFilterChip
import com.choom.app.core.design.components.ChoomIconButton
import com.choom.app.core.design.components.ChoomTextField
import com.choom.app.core.design.components.ChoomTrackRow
import com.choom.app.core.design.theme.ChoomMonoStyle
import com.choom.app.core.design.theme.ChoomSpacing
import com.choom.app.core.design.theme.ChoomTheme
import com.choom.app.search.SearchNormalizer
import com.choom.app.ui.model.SearchCategory
import com.choom.app.ui.state.ChoomAppUiState

@Composable
fun SearchScreen(
    state: ChoomAppUiState,
    onQueryChange: (String) -> Unit,
    onCategoryChange: (SearchCategory) -> Unit,
    onPlayTrack: (String) -> Unit,
    onOpenTrackDetails: (String) -> Unit,
    onPlayAlbum: (String) -> Unit = {},
    onPlayArtist: (String) -> Unit = {},
    onPlayPlaylist: (String, Boolean) -> Unit = { _, _ -> },
    onSubmitQuery: (String) -> Unit = {},
    onRemoveHistoryItem: (String) -> Unit = {},
    onClearHistory: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens
    val query = state.searchQuery.trim()
    val normQuery = remember(query) { SearchNormalizer.normalizeText(query) }

    val matchingTracks = remember(normQuery, state.tracks, state.searchCategory) {
        if (state.searchCategory != SearchCategory.ALL && state.searchCategory != SearchCategory.SONGS) {
            emptyList()
        } else if (normQuery.isEmpty()) {
            emptyList()
        } else {
            state.tracks.filter {
                SearchNormalizer.matchesNormalized(it.title, normQuery) ||
                    SearchNormalizer.matchesNormalized(it.artist, normQuery) ||
                    SearchNormalizer.matchesNormalized(it.album, normQuery) ||
                    SearchNormalizer.matchesNormalized(it.codecLabel, normQuery)
            }
        }
    }

    val matchingAlbums = remember(normQuery, state.albums, state.searchCategory) {
        if (state.searchCategory != SearchCategory.ALL && state.searchCategory != SearchCategory.ALBUMS) {
            emptyList()
        } else if (normQuery.isEmpty()) {
            emptyList()
        } else {
            state.albums.filter {
                SearchNormalizer.matchesNormalized(it.title, normQuery) ||
                    SearchNormalizer.matchesNormalized(it.artist, normQuery)
            }
        }
    }

    val matchingArtists = remember(normQuery, state.artists, state.searchCategory) {
        if (state.searchCategory != SearchCategory.ALL && state.searchCategory != SearchCategory.ARTISTS) {
            emptyList()
        } else if (normQuery.isEmpty()) {
            emptyList()
        } else {
            state.artists.filter {
                SearchNormalizer.matchesNormalized(it.name, normQuery)
            }
        }
    }

    val matchingPlaylists = remember(normQuery, state.playlists, state.searchCategory) {
        if (state.searchCategory != SearchCategory.ALL && state.searchCategory != SearchCategory.PLAYLISTS) {
            emptyList()
        } else if (normQuery.isEmpty()) {
            emptyList()
        } else {
            state.playlists.filter {
                SearchNormalizer.matchesNormalized(it.name, normQuery) ||
                    SearchNormalizer.matchesNormalized(it.description, normQuery)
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
            placeholder = "Search songs, albums, artists, playlists, or codecs",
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
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    if (query.isNotEmpty()) onSubmitQuery(query)
                }
            )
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
            verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
        ) {
            if (normQuery.isEmpty()) {
                if (state.recentSearches.isEmpty()) {
                    item {
                        ChoomEmptyStateCard(
                            title = "No search history",
                            description = "Searches you perform appear here so you can revisit them anytime."
                        )
                    }
                } else {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Search history",
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.colors.textSecondary
                            )
                            ChoomButton(
                                onClick = onClearHistory,
                                variant = ChoomButtonVariant.OUTLINED
                            ) {
                                Text("Clear all")
                            }
                        }
                    }
                    items(state.recentSearches, key = { it }) { term ->
                        ChoomCard(
                            onClick = { onQueryChange(term) },
                            contentPadding = PaddingValues(
                                horizontal = ChoomSpacing.space3,
                                vertical = ChoomSpacing.space2
                            )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.History,
                                    contentDescription = null,
                                    tint = tokens.colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = term,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = tokens.colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                ChoomIconButton(onClick = { onRemoveHistoryItem(term) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Remove $term from search history",
                                        tint = tokens.colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (
                matchingTracks.isEmpty() &&
                matchingAlbums.isEmpty() &&
                matchingArtists.isEmpty() &&
                matchingPlaylists.isEmpty()
            ) {
                item {
                    ChoomEmptyStateCard(
                        title = "No results for \"$query\"",
                        description = "Try another title, artist name, playlist, or codec like FLAC or MP3.",
                        actionLabel = "Clear query",
                        onAction = { onQueryChange("") }
                    )
                }
            } else {
                if (matchingPlaylists.isNotEmpty()) {
                    item {
                        Text(
                            text = "Playlists",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.colors.textSecondary
                        )
                    }
                    items(matchingPlaylists, key = { it.id }) { pl ->
                        ChoomCard(
                            modifier = Modifier.clickable {
                                if (query.isNotEmpty()) onSubmitQuery(query)
                                onPlayPlaylist(pl.id, false)
                            }
                        ) {
                            Text(
                                text = pl.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.colors.textPrimary
                            )
                            Text(
                                text = "${pl.trackIds.size} tracks · ${pl.description}",
                                style = ChoomMonoStyle,
                                color = tokens.colors.textSecondary
                            )
                        }
                    }
                }

                if (matchingArtists.isNotEmpty()) {
                    item {
                        Text(
                            text = "Artists",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.colors.textSecondary
                        )
                    }
                    items(matchingArtists, key = { it.id }) { artist ->
                        ChoomCard(
                            modifier = Modifier.clickable {
                                if (query.isNotEmpty()) onSubmitQuery(query)
                                onPlayArtist(artist.name)
                            }
                        ) {
                            Text(
                                text = artist.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.colors.textPrimary
                            )
                            Text(
                                text = "${artist.albumCount} albums · ${artist.trackCount} tracks",
                                style = ChoomMonoStyle,
                                color = tokens.colors.textSecondary
                            )
                        }
                    }
                }

                if (matchingAlbums.isNotEmpty()) {
                    item {
                        Text(
                            text = "Albums",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.colors.textSecondary
                        )
                    }
                    items(matchingAlbums, key = { it.id }) { album ->
                        ChoomCard(
                            modifier = Modifier.clickable {
                                if (query.isNotEmpty()) onSubmitQuery(query)
                                onPlayAlbum(album.title)
                            }
                        ) {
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
                            artworkUri = track.artworkUri,
                            isPlaying = track.id == state.currentTrackId && state.isPlaying,
                            isUnavailable = track.isUnavailable,
                            onClick = {
                                if (query.isNotEmpty()) onSubmitQuery(query)
                                onPlayTrack(track.id)
                            },
                            onMoreClick = { onOpenTrackDetails(track.id) }
                        )
                    }
                }
            }
        }
    }
}

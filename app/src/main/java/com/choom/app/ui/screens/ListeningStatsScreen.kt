package com.choom.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.choom.app.core.design.components.ChoomButton
import com.choom.app.core.design.components.ChoomButtonVariant
import com.choom.app.core.design.components.ChoomCard
import com.choom.app.core.design.components.ChoomConfirmDialog
import com.choom.app.core.design.components.ChoomEmptyStateCard
import com.choom.app.core.design.components.ChoomFilterChip
import com.choom.app.core.design.components.ChoomIconButton
import com.choom.app.core.design.components.ChoomTagBadge
import com.choom.app.core.design.components.ChoomTrackRow
import com.choom.app.core.design.theme.ChoomMonoStyle
import com.choom.app.core.design.theme.ChoomSpacing
import com.choom.app.core.design.theme.ChoomTheme
import com.choom.app.library.StatsPeriod
import com.choom.app.ui.state.ChoomAppUiState

@Composable
fun ListeningStatsScreen(
    state: ChoomAppUiState,
    onBack: () -> Unit,
    onSelectPeriod: (StatsPeriod) -> Unit,
    onPlayTrack: (String) -> Unit,
    onOpenTrackDetails: (String) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens
    var showClearConfirm by remember { mutableStateOf(false) }

    val totalMinutes = (state.totalListeningMs / 60_000L).coerceAtLeast(0L)
    val trackById = remember(state.tracks) { state.tracks.associateBy { it.id } }
    val recentTracks = remember(state.recentTrackIds, trackById) {
        state.recentTrackIds.mapNotNull { trackById[it] }.take(10)
    }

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
                        text = "Listening statistics",
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.colors.textPrimary,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "On-device only · Skips under 5s excluded",
                        style = ChoomMonoStyle,
                        color = tokens.colors.textSecondary
                    )
                }
            }
        }

        // Period selector
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)) {
                items(StatsPeriod.entries) { period ->
                    ChoomFilterChip(
                        label = period.label,
                        selected = state.statsPeriod == period,
                        onClick = { onSelectPeriod(period) }
                    )
                }
            }
        }

        // Summary metrics card
        item {
            ChoomCard(emphasized = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatColumn(label = "Minutes", value = "$totalMinutes")
                    StatColumn(label = "Completed", value = "${state.completedPlaysCount}")
                    StatColumn(label = "Tracks", value = "${state.topPlayedCount}")
                }
                Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                ChoomButton(
                    onClick = { showClearConfirm = true },
                    variant = ChoomButtonVariant.OUTLINED,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Clear listening history")
                }
            }
        }

        if (state.topTrackStats.isEmpty() && recentTracks.isEmpty()) {
            item {
                ChoomEmptyStateCard(
                    title = "No qualifying plays in ${state.statsPeriod.label.lowercase()}",
                    description = "Listen to tracks for at least 5 seconds to populate local play counts and listening duration."
                )
            }
        }

        if (state.topTrackStats.isNotEmpty()) {
            item {
                Text(
                    text = "Most played tracks",
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.colors.textPrimary
                )
            }
            items(state.topTrackStats.take(10), key = { it.track.id }) { stat ->
                val mins = (stat.totalListenedMs / 60_000L).coerceAtLeast(1L)
                ChoomCard(
                    modifier = Modifier.clickable { onPlayTrack(stat.track.id) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stat.track.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.colors.textPrimary
                            )
                            Text(
                                text = "${stat.track.artist} · ${stat.track.album}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.colors.textSecondary
                            )
                        }
                        ChoomTagBadge(
                            text = "${stat.playCount}x · ${mins}m",
                            highlighted = true
                        )
                    }
                }
            }
        }

        if (state.topArtistStats.isNotEmpty()) {
            item {
                Text(
                    text = "Top artists",
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.colors.textPrimary
                )
            }
            item {
                ChoomCard {
                    Column(verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)) {
                        state.topArtistStats.take(5).forEach { artistStat ->
                            val mins = (artistStat.totalListenedMs / 60_000L).coerceAtLeast(1L)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = artistStat.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.colors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${artistStat.playCount} plays · ${mins}m",
                                    style = ChoomMonoStyle,
                                    color = tokens.colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        if (state.topAlbumStats.isNotEmpty()) {
            item {
                Text(
                    text = "Top albums",
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.colors.textPrimary
                )
            }
            item {
                ChoomCard {
                    Column(verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)) {
                        state.topAlbumStats.take(5).forEach { albumStat ->
                            val mins = (albumStat.totalListenedMs / 60_000L).coerceAtLeast(1L)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = albumStat.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.colors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${albumStat.playCount} plays · ${mins}m",
                                    style = ChoomMonoStyle,
                                    color = tokens.colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        if (recentTracks.isNotEmpty()) {
            item {
                Text(
                    text = "Recently played",
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.colors.textPrimary
                )
            }
            itemsIndexed(recentTracks, key = { _, t -> "recent-${t.id}" }) { idx, track ->
                ChoomTrackRow(
                    index = idx + 1,
                    title = track.title,
                    artist = track.artist,
                    durationFormatted = track.durationLabel,
                    codecLabel = track.codecLabel,
                    artworkSeed = track.artworkSeed,
                    artworkUri = track.artworkUri,
                    isPlaying = state.isPlaying && track.id == state.currentTrackId,
                    isUnavailable = track.isUnavailable,
                    onClick = { onPlayTrack(track.id) },
                    onMoreClick = { onOpenTrackDetails(track.id) }
                )
            }
        }
    }

    if (showClearConfirm) {
        ChoomConfirmDialog(
            title = "Clear listening history?",
            body = "Play counts, recent playback order, and listening duration stats will be reset to zero. Your library and playlists remain intact.",
            confirmLabel = "Clear history",
            isDestructive = true,
            onConfirm = {
                onClearHistory()
                showClearConfirm = false
            },
            onDismiss = { showClearConfirm = false }
        )
    }
}

@Composable
private fun StatColumn(label: String, value: String) {
    val tokens = ChoomTheme.tokens
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineLarge,
            color = if (tokens.isDark) tokens.colors.actionPrimary else tokens.colors.textPrimary
        )
        Text(
            text = label,
            style = ChoomMonoStyle,
            color = tokens.colors.textSecondary
        )
    }
}

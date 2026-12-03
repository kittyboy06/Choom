package com.choom.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.choom.app.core.design.components.ChoomArtwork
import com.choom.app.core.design.components.ChoomButton
import com.choom.app.core.design.components.ChoomButtonVariant
import com.choom.app.core.design.components.ChoomErrorBanner
import com.choom.app.core.design.components.ChoomIconButton
import com.choom.app.core.design.components.ChoomTagBadge
import com.choom.app.core.design.theme.ChoomMonoStyle
import com.choom.app.core.design.theme.ChoomSpacing
import com.choom.app.core.design.theme.ChoomTheme
import com.choom.app.ui.model.RepeatMode
import com.choom.app.ui.state.ChoomAppUiState

@Composable
fun NowPlayingScreen(
    state: ChoomAppUiState,
    onDismiss: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenMetadata: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSeek: (Float) -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onRetryPlayback: () -> Unit = {},
    onOpenAudioEffects: () -> Unit = {},
    onCyclePlaybackSpeed: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens
    val track = state.currentTrack ?: return

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.colors.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ChoomSpacing.space5, vertical = ChoomSpacing.space3),
        verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space4)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChoomIconButton(
                onClick = onDismiss,
                outlined = tokens.elevation.usesHardShadow
            ) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Close Now Playing")
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Playing from album",
                    style = ChoomMonoStyle,
                    color = tokens.colors.textSecondary
                )
                Text(
                    text = track.album,
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space1)) {
                ChoomIconButton(
                    onClick = { onOpenMetadata(track.id) },
                    outlined = tokens.elevation.usesHardShadow
                ) {
                    Icon(Icons.Outlined.EditNote, contentDescription = "Track details and metadata")
                }
            }
        }

        // Artwork Stage (the centerpiece visual moment)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ChoomSpacing.space2),
            contentAlignment = Alignment.Center
        ) {
            ChoomArtwork(
                seed = track.artworkSeed,
                artworkUri = track.artworkUri,
                contentDescription = "${track.album} cover art",
                emphasized = true,
                showAmbientBackdrop = state.artworkAmbienceEnabled,
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .aspectRatio(1f)
            )
        }

        if (state.playbackError != null) {
            ChoomErrorBanner(
                title = "Playback error",
                message = state.playbackError,
                actionLabel = "Retry",
                onAction = onRetryPlayback
            )
        }

        // Metadata row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space1)
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.displayMedium,
                    color = tokens.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${track.artist} · ${track.album}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = tokens.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChoomTagBadge(
                    text = track.codecLabel,
                    highlighted = true
                )
                ChoomIconButton(
                    onClick = { onToggleFavorite(track.id) },
                    selected = track.isFavorite,
                    outlined = tokens.elevation.usesHardShadow
                ) {
                    Icon(
                        imageVector = if (track.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (track.isFavorite) "Remove favorite" else "Mark favorite",
                        tint = if (track.isFavorite && tokens.isDark) {
                            tokens.colors.actionSecondary
                        } else {
                            tokens.colors.textPrimary
                        }
                    )
                }
            }
        }

        // Scrubber & tabular timestamps
        Column(modifier = Modifier.fillMaxWidth()) {
            Slider(
                value = state.playbackProgress,
                onValueChange = onSeek,
                colors = SliderDefaults.colors(
                    thumbColor = tokens.colors.actionPrimary,
                    activeTrackColor = tokens.colors.actionPrimary,
                    inactiveTrackColor = tokens.colors.surfaceAlt
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatMillis(state.playbackPositionMs),
                    style = ChoomMonoStyle,
                    color = tokens.colors.textSecondary
                )
                Text(
                    text = track.durationLabel,
                    style = ChoomMonoStyle,
                    color = tokens.colors.textSecondary
                )
            }
        }

        // Transport controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChoomIconButton(
                onClick = onToggleShuffle,
                selected = state.shuffleEnabled
            ) {
                Icon(Icons.Filled.Shuffle, contentDescription = "Toggle shuffle")
            }

            ChoomIconButton(
                onClick = onPrevious,
                outlined = tokens.elevation.usesHardShadow
            ) {
                Icon(
                    Icons.Filled.SkipPrevious,
                    contentDescription = "Previous track",
                    modifier = Modifier.size(28.dp)
                )
            }

            ChoomButton(
                onClick = onTogglePlayPause,
                modifier = Modifier.size(width = 88.dp, height = 56.dp)
            ) {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (state.isPlaying) "Pause" else "Play",
                    modifier = Modifier.size(30.dp)
                )
            }

            ChoomIconButton(
                onClick = onNext,
                outlined = tokens.elevation.usesHardShadow
            ) {
                Icon(
                    Icons.Filled.SkipNext,
                    contentDescription = "Next track",
                    modifier = Modifier.size(28.dp)
                )
            }

            ChoomIconButton(
                onClick = onCycleRepeat,
                selected = state.repeatMode != RepeatMode.OFF
            ) {
                Icon(
                    imageVector = if (state.repeatMode == RepeatMode.ONE) {
                        Icons.Filled.RepeatOne
                    } else {
                        Icons.Filled.Repeat
                    },
                    contentDescription = "Cycle repeat mode (${state.repeatMode.name})"
                )
            }
        }

        // Bottom actions: Lyrics, Queue, Output route
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
        ) {
            ChoomButton(
                onClick = onOpenLyrics,
                variant = ChoomButtonVariant.OUTLINED,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.Lyrics, contentDescription = null)
                Text("Lyrics")
            }
            ChoomButton(
                onClick = onOpenQueue,
                variant = ChoomButtonVariant.OUTLINED,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.AutoMirrored.Outlined.QueueMusic, contentDescription = null)
                Text("Queue (${state.queueTrackIds.size})")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
        ) {
            ChoomButton(
                onClick = onOpenAudioEffects,
                variant = ChoomButtonVariant.OUTLINED,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Headphones,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                val eqBadge = if (state.audioEffects.bypassEnabled) "EQ Bypassed" else {
                    state.audioEffects.profiles.firstOrNull { it.id == state.audioEffects.activeProfileId }?.name ?: "Effects"
                }
                Text("${state.outputRouteLabel} · $eqBadge")
            }
            ChoomButton(
                onClick = onCyclePlaybackSpeed,
                variant = ChoomButtonVariant.SECONDARY
            ) {
                val speedText = if (state.playbackSpeed == 1.0f || state.playbackSpeed == 2.0f) {
                    "${state.playbackSpeed.toInt()}.0x"
                } else {
                    "${state.playbackSpeed}x"
                }
                Text(speedText)
            }
        }
    }
}

private fun formatMillis(ms: Long): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val mins = totalSec / 60
    val secs = totalSec % 60
    return "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
}

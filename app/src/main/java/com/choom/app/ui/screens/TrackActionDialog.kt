package com.choom.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.QueuePlayNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import com.choom.app.core.design.components.ChoomButton
import com.choom.app.core.design.components.ChoomButtonVariant
import com.choom.app.core.design.components.ChoomCard
import com.choom.app.core.design.theme.ChoomMonoStyle
import com.choom.app.core.design.theme.ChoomSpacing
import com.choom.app.core.design.theme.ChoomTheme
import com.choom.app.ui.model.UiPlaylist
import com.choom.app.ui.model.UiTrack
import com.choom.app.ui.model.UiTrackStat

@Composable
fun TrackActionDialog(
    track: UiTrack,
    playlists: List<UiPlaylist>,
    trackStat: UiTrackStat? = null,
    onDismiss: () -> Unit,
    onPlayNext: (String) -> Unit,
    onAddToQueue: (String) -> Unit,
    onAddToPlaylist: (playlistId: String, trackId: String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onEditMetadata: (String) -> Unit
) {
    val tokens = ChoomTheme.tokens
    var showPlaylistPicker by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        ChoomCard(
            emphasized = true,
            backgroundColor = tokens.colors.surfaceRaised,
            cornerRadius = tokens.shapes.dialogRadius
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${track.artist} · ${track.codecLabel}",
                    style = ChoomMonoStyle,
                    color = tokens.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (trackStat != null) {
                    val mins = (trackStat.totalListenedMs / 60_000L).coerceAtLeast(1L)
                    Text(
                        text = "${trackStat.playCount} plays · ${mins} min listened",
                        style = ChoomMonoStyle,
                        color = tokens.colors.actionPrimary
                    )
                }
                Spacer(modifier = Modifier.height(ChoomSpacing.space1))

                if (!showPlaylistPicker) {
                    ChoomButton(
                        onClick = {
                            onPlayNext(track.id)
                            onDismiss()
                        },
                        variant = ChoomButtonVariant.PRIMARY,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.QueuePlayNext, contentDescription = null)
                        Text("Play next")
                    }
                    ChoomButton(
                        onClick = {
                            onAddToQueue(track.id)
                            onDismiss()
                        },
                        variant = ChoomButtonVariant.OUTLINED,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.PlaylistPlay, contentDescription = null)
                        Text("Add to queue")
                    }
                    ChoomButton(
                        onClick = { showPlaylistPicker = true },
                        variant = ChoomButtonVariant.OUTLINED,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.PlaylistAdd, contentDescription = null)
                        Text("Add to playlist")
                    }
                    ChoomButton(
                        onClick = {
                            onToggleFavorite(track.id)
                            onDismiss()
                        },
                        variant = ChoomButtonVariant.OUTLINED,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = if (track.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = null
                        )
                        Text(if (track.isFavorite) "Remove favorite" else "Add to favorites")
                    }
                    ChoomButton(
                        onClick = {
                            onEditMetadata(track.id)
                            onDismiss()
                        },
                        variant = ChoomButtonVariant.SECONDARY,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.EditNote, contentDescription = null)
                        Text("Track details & tags")
                    }
                } else {
                    Text(
                        text = "Select playlist",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.colors.textPrimary
                    )
                    if (playlists.isEmpty()) {
                        Text(
                            text = "No playlists yet. Create one in Library → Playlists.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.colors.textSecondary
                        )
                    } else {
                        playlists.forEach { playlist ->
                            ChoomButton(
                                onClick = {
                                    onAddToPlaylist(playlist.id, track.id)
                                    onDismiss()
                                },
                                variant = ChoomButtonVariant.OUTLINED,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(playlist.name)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
                    ) {
                        ChoomButton(
                            onClick = { showPlaylistPicker = false },
                            variant = ChoomButtonVariant.SECONDARY,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Back")
                        }
                        ChoomButton(
                            onClick = onDismiss,
                            variant = ChoomButtonVariant.OUTLINED,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Close")
                        }
                    }
                }
            }
        }
    }
}

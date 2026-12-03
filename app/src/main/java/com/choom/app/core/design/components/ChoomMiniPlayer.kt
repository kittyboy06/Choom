package com.choom.app.core.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.choom.app.core.design.theme.ChoomSpacing
import com.choom.app.core.design.theme.ChoomTheme

@Composable
fun ChoomMiniPlayer(
    title: String,
    artist: String,
    artworkSeed: Int,
    progress: Float,
    isPlaying: Boolean,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier,
    artworkUri: String? = null
) {
    val tokens = ChoomTheme.tokens
    val shape = RoundedCornerShape(tokens.shapes.cardRadius)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = ChoomSpacing.space3, vertical = ChoomSpacing.space1)
            .choomHardShadow(
                enabled = tokens.elevation.usesHardShadow,
                offset = tokens.elevation.shadowMediumOffset,
                cornerRadius = tokens.shapes.cardRadius,
                shadowColor = tokens.colors.border
            )
            .clip(shape)
            .background(tokens.colors.surfaceRaised, shape)
            .border(tokens.elevation.cardBorderWidth, tokens.colors.border, shape)
            .clickable(onClick = onOpenNowPlaying)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = tokens.colors.actionPrimary,
                trackColor = tokens.colors.surfaceAlt
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ChoomSpacing.space3, vertical = ChoomSpacing.space2),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChoomArtwork(
                    seed = artworkSeed,
                    artworkUri = artworkUri,
                    contentDescription = "Now playing artwork",
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.width(ChoomSpacing.space3))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                ChoomIconButton(
                    onClick = onTogglePlayPause,
                    outlined = tokens.elevation.usesHardShadow,
                    selected = !tokens.isDark
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play"
                    )
                }
                ChoomIconButton(onClick = onNext) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = "Next track"
                    )
                }
            }
        }
    }
}

package com.choom.app.core.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.choom.app.core.design.theme.ChoomMonoStyle
import com.choom.app.core.design.theme.ChoomSpacing
import com.choom.app.core.design.theme.ChoomTheme

@Composable
fun ChoomTrackRow(
    index: Int,
    title: String,
    artist: String,
    durationFormatted: String,
    codecLabel: String,
    artworkSeed: Int,
    isPlaying: Boolean,
    isUnavailable: Boolean = false,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDivider: Boolean = true,
    artworkUri: String? = null
) {
    val tokens = ChoomTheme.tokens
    val rowBg = when {
        isPlaying && !tokens.isDark -> tokens.colors.selected
        isPlaying && tokens.isDark -> tokens.colors.surfaceAlt
        else -> tokens.colors.surface
    }
    val rowShape = RoundedCornerShape(tokens.shapes.cardRadius)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp)
                .clip(rowShape)
                .background(rowBg, rowShape)
                .then(
                    if (isPlaying && !tokens.isDark) {
                        Modifier.border(tokens.elevation.cardBorderWidth, tokens.colors.border, rowShape)
                    } else {
                        Modifier
                    }
                )
                .clickable(enabled = !isUnavailable, onClick = onClick)
                .padding(horizontal = ChoomSpacing.space3, vertical = ChoomSpacing.space2)
                .semantics {
                    contentDescription = buildString {
                        append(title)
                        append(" by ")
                        append(artist)
                        if (isPlaying) append(", currently playing")
                        if (isUnavailable) append(", file unavailable")
                    }
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (tokens.isDark && isPlaying) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(36.dp)
                        .background(tokens.colors.actionPrimary, RoundedCornerShape(2.dp))
                )
                Spacer(modifier = Modifier.width(ChoomSpacing.space2))
            }

            // Aligned track index / equalizer column (28.dp)
            Box(
                modifier = Modifier.width(28.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isPlaying) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = "Playing",
                        tint = if (tokens.isDark) tokens.colors.actionPrimary else tokens.colors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text(
                        text = index.toString().padStart(2, '0'),
                        style = ChoomMonoStyle,
                        color = tokens.colors.textSubtle
                    )
                }
            }

            Spacer(modifier = Modifier.width(ChoomSpacing.space2))

            ChoomArtwork(
                seed = artworkSeed,
                artworkUri = artworkUri,
                contentDescription = null,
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
                    color = if (isUnavailable) tokens.colors.disabledText else tokens.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
                ) {
                    Text(
                        text = if (isUnavailable) "$artist · Unavailable" else artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isUnavailable) tokens.colors.warning else tokens.colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    ChoomTagBadge(text = codecLabel)
                }
            }

            Spacer(modifier = Modifier.width(ChoomSpacing.space2))

            Text(
                text = durationFormatted,
                style = ChoomMonoStyle,
                color = if (isPlaying && tokens.isDark) tokens.colors.actionPrimary else tokens.colors.textSecondary
            )

            ChoomIconButton(onClick = onMoreClick) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = "Track options for $title",
                    tint = tokens.colors.textSecondary
                )
            }
        }
        if (showDivider && !isPlaying) {
            HorizontalDivider(
                thickness = tokens.elevation.dividerWidth,
                color = tokens.colors.divider.copy(alpha = 0.65f),
                modifier = Modifier.padding(horizontal = ChoomSpacing.space3)
            )
        }
    }
}

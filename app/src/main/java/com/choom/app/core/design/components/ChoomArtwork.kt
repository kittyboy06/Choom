package com.choom.app.core.design.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.choom.app.core.design.theme.ChoomTheme

/**
 * Presentation-only album artwork frame.
 * Preserves the underlying cover art intact while adapting surrounding frame, shadow,
 * or ambient backdrop per theme (Section 7 of CHOOM_Theme_Design_Specification).
 */
@Composable
fun ChoomArtwork(
    seed: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    artworkUri: String? = null,
    emphasized: Boolean = false,
    showAmbientBackdrop: Boolean = false
) {
    val context = LocalContext.current
    val maxPx = if (emphasized) 768 else 256
    val embeddedBitmap by produceState<ImageBitmap?>(
        initialValue = AlbumArtCache.getCached(artworkUri, maxPx),
        key1 = artworkUri,
        key2 = maxPx
    ) {
        value = if (artworkUri != null) {
            AlbumArtCache.loadOrNull(context, artworkUri, maxPx)
        } else {
            null
        }
    }
    val tokens = ChoomTheme.tokens
    val radius = tokens.shapes.artworkRadius
    val shape = RoundedCornerShape(radius)
    val frameBorder = if (emphasized && tokens.isDark) {
        tokens.colors.actionPrimary.copy(alpha = 0.55f)
    } else {
        tokens.colors.border
    }

    Box(
        modifier = modifier.then(
            if (contentDescription != null) {
                Modifier.semantics { this.contentDescription = contentDescription }
            } else {
                Modifier
            }
        )
    ) {
        if (showAmbientBackdrop && tokens.elevation.usesAmbientGlow) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(2.dp)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tokens.colors.artworkAmbientPrimary.copy(alpha = 0.22f),
                                tokens.colors.artworkAmbientSecondary.copy(alpha = 0.14f),
                                Color.Transparent
                            )
                        ),
                        shape = RoundedCornerShape(radius + 8.dp)
                    )
            )
        }

        if (emphasized && tokens.elevation.usesHardShadow) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 6.dp, y = 6.dp)
                    .background(tokens.colors.actionSecondary, shape)
                    .border(tokens.elevation.cardBorderWidth, tokens.colors.border, shape)
            )
        }

        val shadowOffset: Dp = if (tokens.elevation.usesHardShadow && !emphasized) {
            tokens.elevation.shadowSmallOffset
        } else {
            0.dp
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .choomHardShadow(
                    enabled = shadowOffset > 0.dp,
                    offset = shadowOffset,
                    cornerRadius = radius,
                    shadowColor = tokens.colors.border
                )
                .clip(shape)
                .background(tokens.colors.surfaceAlt, shape)
                .border(tokens.elevation.cardBorderWidth, frameBorder, shape),
            contentAlignment = Alignment.Center
        ) {
            val bmp = embeddedBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                ProceduralCoverArt(
                    seed = seed,
                    isDark = tokens.isDark,
                    modifier = Modifier.fillMaxSize()
                )
                if (seed == 0) {
                    Icon(
                        imageVector = Icons.Outlined.Album,
                        contentDescription = contentDescription,
                        tint = tokens.colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun ProceduralCoverArt(
    seed: Int,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val palettes = listOf(
        Triple(Color(0xFF1E293B), Color(0xFF00E5FF), Color(0xFFFF3D9A)),
        Triple(Color(0xFF231F20), Color(0xFFFFE347), Color(0xFFFF684A)),
        Triple(Color(0xFF14242E), Color(0xFF36D399), Color(0xFF70C8F2)),
        Triple(Color(0xFF2B213A), Color(0xFFA78BFA), Color(0xFFF5D547)),
        Triple(Color(0xFF2C1D1B), Color(0xFFFF684A), Color(0xFFB7F36B)),
        Triple(Color(0xFF132226), Color(0xFF70C8F2), Color(0xFFFFE347))
    )
    val idx = (seed and 0x7FFFFFFF) % palettes.size
    val (base, accentA, accentB) = palettes[idx]
    val backdrop = if (isDark) base else base.copy(alpha = 0.92f)

    Canvas(modifier = modifier) {
        drawRect(color = backdrop)
        val w = size.width
        val h = size.height

        when (idx % 3) {
            0 -> {
                drawCircle(
                    color = accentA.copy(alpha = 0.88f),
                    radius = w * 0.28f,
                    center = Offset(w * 0.36f, h * 0.38f)
                )
                drawCircle(
                    color = accentB.copy(alpha = 0.72f),
                    radius = w * 0.22f,
                    center = Offset(w * 0.68f, h * 0.66f),
                    style = Stroke(width = (w * 0.06f).coerceAtLeast(2f))
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.35f),
                    start = Offset(w * 0.12f, h * 0.82f),
                    end = Offset(w * 0.88f, h * 0.82f),
                    strokeWidth = (w * 0.03f).coerceAtLeast(1.5f)
                )
            }
            1 -> {
                drawRect(
                    color = accentA,
                    topLeft = Offset(w * 0.14f, h * 0.16f),
                    size = Size(w * 0.48f, h * 0.48f)
                )
                drawRect(
                    color = accentB,
                    topLeft = Offset(w * 0.42f, h * 0.42f),
                    size = Size(w * 0.44f, h * 0.44f)
                )
                drawCircle(
                    color = backdrop,
                    radius = w * 0.12f,
                    center = Offset(w * 0.5f, h * 0.5f)
                )
            }
            else -> {
                val barCount = 5
                val barWidth = w / (barCount * 2f)
                for (i in 0 until barCount) {
                    val heightFraction = 0.28f + ((i * 17 + seed) % 5) * 0.11f
                    val barColor = if (i % 2 == 0) accentA else accentB
                    val left = w * 0.14f + i * barWidth * 1.65f
                    val top = h * (0.85f - heightFraction)
                    drawRect(
                        color = barColor,
                        topLeft = Offset(left, top),
                        size = Size(barWidth, h * heightFraction)
                    )
                }
            }
        }
    }
}

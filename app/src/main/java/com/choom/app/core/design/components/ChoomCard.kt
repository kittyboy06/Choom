package com.choom.app.core.design.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.choom.app.core.design.theme.ChoomSpacing
import com.choom.app.core.design.theme.ChoomTheme

@Composable
fun ChoomCard(
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
    backgroundColor: Color? = null,
    borderColor: Color? = null,
    cornerRadius: Dp? = null,
    contentPadding: PaddingValues = PaddingValues(ChoomSpacing.space4),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = ChoomTheme.tokens
    val resolvedRadius = cornerRadius ?: if (emphasized) {
        tokens.shapes.largeCardRadius
    } else {
        tokens.shapes.cardRadius
    }
    val shape = RoundedCornerShape(resolvedRadius)
    val resolvedBg = backgroundColor ?: tokens.colors.surface
    val resolvedBorder = borderColor ?: if (emphasized && tokens.isDark) {
        tokens.colors.borderStrong
    } else {
        tokens.colors.border
    }
    val borderWidth = if (emphasized) {
        tokens.elevation.emphasizedBorderWidth
    } else {
        tokens.elevation.cardBorderWidth
    }
    val shadowOffset = when {
        !tokens.elevation.usesHardShadow -> 0.dp
        emphasized -> tokens.elevation.shadowMediumOffset
        else -> tokens.elevation.shadowSmallOffset
    }

    Box(
        modifier = modifier
            .choomHardShadow(
                enabled = tokens.elevation.usesHardShadow,
                offset = shadowOffset,
                cornerRadius = resolvedRadius,
                shadowColor = tokens.colors.border
            )
            .clip(shape)
            .background(resolvedBg, shape)
            .border(BorderStroke(borderWidth, resolvedBorder), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun ChoomTagBadge(
    text: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    accentColor: Color? = null
) {
    val tokens = ChoomTheme.tokens
    val shape = RoundedCornerShape(tokens.shapes.chipRadius)
    val bg = when {
        accentColor != null -> accentColor
        highlighted && !tokens.isDark -> tokens.colors.tertiary
        highlighted && tokens.isDark -> tokens.colors.surfaceRaised
        else -> tokens.colors.surfaceAlt
    }
    val fg = when {
        accentColor != null -> tokens.colors.onActionPrimary
        highlighted && tokens.isDark -> tokens.colors.actionPrimary
        else -> tokens.colors.textPrimary
    }
    val border = if (highlighted && tokens.isDark) {
        tokens.colors.actionPrimary.copy(alpha = 0.6f)
    } else {
        tokens.colors.border
    }

    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = fg,
        modifier = modifier
            .clip(shape)
            .background(bg, shape)
            .border(tokens.elevation.dividerWidth, border, shape)
            .padding(horizontal = ChoomSpacing.space2, vertical = 2.dp)
    )
}

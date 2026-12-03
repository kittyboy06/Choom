package com.choom.app.core.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.choom.app.core.design.theme.ChoomSpacing
import com.choom.app.core.design.theme.ChoomTheme

@Composable
fun ChoomFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens
    val shape = RoundedCornerShape(tokens.shapes.chipRadius)
    val bgColor = when {
        selected && !tokens.isDark -> tokens.colors.actionPrimary
        selected && tokens.isDark -> tokens.colors.surfaceRaised
        else -> tokens.colors.surface
    }
    val textColor = when {
        selected && !tokens.isDark -> tokens.colors.onActionPrimary
        selected && tokens.isDark -> tokens.colors.actionPrimary
        else -> tokens.colors.textSecondary
    }
    val borderColor = when {
        selected && tokens.isDark -> tokens.colors.actionPrimary
        selected && !tokens.isDark -> tokens.colors.border
        else -> tokens.colors.border
    }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .choomHardShadow(
                enabled = tokens.elevation.usesHardShadow && selected,
                offset = tokens.elevation.shadowSmallOffset,
                cornerRadius = tokens.shapes.chipRadius,
                shadowColor = tokens.colors.border
            )
            .clip(shape)
            .background(bgColor, shape)
            .border(tokens.elevation.buttonBorderWidth, borderColor, shape)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = ChoomSpacing.space3, vertical = ChoomSpacing.space2),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = textColor
        )
    }
}

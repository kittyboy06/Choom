package com.choom.app.core.design.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.choom.app.core.design.theme.ChoomSpacing
import com.choom.app.core.design.theme.ChoomTheme
import kotlin.math.roundToInt

enum class ChoomButtonVariant {
    PRIMARY,
    SECONDARY,
    OUTLINED,
    DESTRUCTIVE
}

fun Modifier.choomHardShadow(
    enabled: Boolean,
    offset: Dp,
    cornerRadius: Dp,
    shadowColor: Color
): Modifier {
    if (!enabled || offset <= 0.dp) return this
    return this.drawBehind {
        val px = offset.toPx()
        val radiusPx = cornerRadius.toPx()
        drawRoundRect(
            color = shadowColor,
            topLeft = Offset(px, px),
            size = size,
            cornerRadius = CornerRadius(radiusPx, radiusPx)
        )
    }
}

@Composable
fun ChoomButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ChoomButtonVariant = ChoomButtonVariant.PRIMARY,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(
        horizontal = ChoomSpacing.space4,
        vertical = ChoomSpacing.space3
    ),
    content: @Composable RowScope.() -> Unit
) {
    val tokens = ChoomTheme.tokens
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val containerColor = when {
        !enabled -> tokens.colors.disabled
        variant == ChoomButtonVariant.PRIMARY -> tokens.colors.actionPrimary
        variant == ChoomButtonVariant.SECONDARY -> tokens.colors.surfaceRaised
        variant == ChoomButtonVariant.OUTLINED -> tokens.colors.surface
        variant == ChoomButtonVariant.DESTRUCTIVE -> tokens.colors.error
        else -> tokens.colors.actionPrimary
    }

    val contentColor = when {
        !enabled -> tokens.colors.disabledText
        variant == ChoomButtonVariant.PRIMARY -> tokens.colors.onActionPrimary
        variant == ChoomButtonVariant.SECONDARY -> tokens.colors.textPrimary
        variant == ChoomButtonVariant.OUTLINED -> tokens.colors.textPrimary
        variant == ChoomButtonVariant.DESTRUCTIVE -> if (tokens.isDark) tokens.colors.backgroundDeep else tokens.colors.surface
        else -> tokens.colors.onActionPrimary
    }

    val borderColor = when {
        !enabled -> tokens.colors.divider
        tokens.elevation.usesHardShadow -> tokens.colors.border
        variant == ChoomButtonVariant.PRIMARY -> tokens.colors.actionPrimary
        variant == ChoomButtonVariant.DESTRUCTIVE -> tokens.colors.error
        else -> tokens.colors.borderStrong
    }

    val radius = tokens.shapes.buttonRadius
    val shadowOffset = if (tokens.elevation.usesHardShadow && enabled && !isPressed) {
        tokens.elevation.shadowSmallOffset
    } else {
        0.dp
    }
    val pressShiftPx = if (tokens.elevation.usesHardShadow && isPressed && enabled) 2 else 0
    val pressScale = if (!tokens.elevation.usesHardShadow && isPressed && enabled) 0.97f else 1f

    val shape = RoundedCornerShape(radius)

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .offset { IntOffset(pressShiftPx, pressShiftPx) }
            .choomHardShadow(
                enabled = tokens.elevation.usesHardShadow && enabled,
                offset = shadowOffset,
                cornerRadius = radius,
                shadowColor = tokens.colors.border
            )
            .clip(shape)
            .background(containerColor, shape)
            .border(BorderStroke(tokens.elevation.buttonBorderWidth, borderColor), shape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            ProvideTextStyle(value = MaterialTheme.typography.labelLarge) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2),
                    verticalAlignment = Alignment.CenterVertically,
                    content = content
                )
            }
        }
    }
}

@Composable
fun ChoomIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    outlined: Boolean = false,
    selected: Boolean = false,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val tokens = ChoomTheme.tokens
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val containerColor = when {
        !enabled -> tokens.colors.disabled
        selected -> tokens.colors.selected
        outlined -> tokens.colors.surface
        else -> Color.Transparent
    }
    val contentColor = when {
        !enabled -> tokens.colors.disabledText
        selected -> tokens.colors.onSelected
        else -> tokens.colors.textPrimary
    }
    val borderColor = when {
        selected && !tokens.isDark -> tokens.colors.border
        selected && tokens.isDark -> tokens.colors.actionPrimary
        outlined -> tokens.colors.border
        else -> Color.Transparent
    }
    val radius = tokens.shapes.buttonRadius
    val shape = RoundedCornerShape(radius)
    val shadowOffset = if (tokens.elevation.usesHardShadow && (outlined || selected) && enabled && !isPressed) {
        tokens.elevation.shadowSmallOffset
    } else {
        0.dp
    }
    val pressScale = if (!tokens.elevation.usesHardShadow && isPressed && enabled) 0.94f else 1f

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .choomHardShadow(
                enabled = shadowOffset > 0.dp,
                offset = shadowOffset,
                cornerRadius = radius,
                shadowColor = tokens.colors.border
            )
            .clip(shape)
            .background(containerColor, shape)
            .then(
                if (borderColor != Color.Transparent) {
                    Modifier.border(tokens.elevation.buttonBorderWidth, borderColor, shape)
                } else {
                    Modifier
                }
            )
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}

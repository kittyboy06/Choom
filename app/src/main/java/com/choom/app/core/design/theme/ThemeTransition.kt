package com.choom.app.core.design.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

@Composable
fun animateChoomTokens(
    target: ChoomTokens,
    reducedMotion: Boolean
): ChoomTokens {
    if (reducedMotion) return target

    val surfaceDuration = 320
    val componentDuration = 260

    @Composable
    fun animColor(value: Color, duration: Int = componentDuration): Color {
        val animated by animateColorAsState(
            targetValue = value,
            animationSpec = tween(durationMillis = duration, easing = EaseInOut),
            label = "choom_color"
        )
        return animated
    }

    @Composable
    fun animDp(value: Dp, duration: Int = componentDuration): Dp {
        val animated by animateDpAsState(
            targetValue = value,
            animationSpec = tween(durationMillis = duration, easing = EaseInOut),
            label = "choom_dp"
        )
        return animated
    }

    return ChoomTokens(
        themeId = target.themeId,
        isDark = target.isDark,
        colors = ChoomColorTokens(
            background = animColor(target.colors.background, surfaceDuration),
            backgroundDeep = animColor(target.colors.backgroundDeep, surfaceDuration),
            surface = animColor(target.colors.surface, surfaceDuration),
            surfaceAlt = animColor(target.colors.surfaceAlt, surfaceDuration),
            surfaceRaised = animColor(target.colors.surfaceRaised, surfaceDuration),
            textPrimary = animColor(target.colors.textPrimary),
            textSecondary = animColor(target.colors.textSecondary),
            textSubtle = animColor(target.colors.textSubtle),
            actionPrimary = animColor(target.colors.actionPrimary),
            onActionPrimary = animColor(target.colors.onActionPrimary),
            actionSecondary = animColor(target.colors.actionSecondary),
            onActionSecondary = animColor(target.colors.onActionSecondary),
            tertiary = animColor(target.colors.tertiary),
            onTertiary = animColor(target.colors.onTertiary),
            focus = animColor(target.colors.focus),
            border = animColor(target.colors.border),
            borderStrong = animColor(target.colors.borderStrong),
            divider = animColor(target.colors.divider),
            selected = animColor(target.colors.selected),
            onSelected = animColor(target.colors.onSelected),
            success = animColor(target.colors.success),
            warning = animColor(target.colors.warning),
            error = animColor(target.colors.error),
            disabled = animColor(target.colors.disabled),
            disabledText = animColor(target.colors.disabledText),
            scrim = animColor(target.colors.scrim),
            artworkAmbientPrimary = animColor(target.colors.artworkAmbientPrimary, 360),
            artworkAmbientSecondary = animColor(target.colors.artworkAmbientSecondary, 360)
        ),
        shapes = ChoomShapeTokens(
            largeCardRadius = animDp(target.shapes.largeCardRadius),
            cardRadius = animDp(target.shapes.cardRadius),
            buttonRadius = animDp(target.shapes.buttonRadius),
            inputRadius = animDp(target.shapes.inputRadius),
            chipRadius = animDp(target.shapes.chipRadius),
            dialogRadius = animDp(target.shapes.dialogRadius),
            artworkRadius = animDp(target.shapes.artworkRadius),
            sheetTopRadius = animDp(target.shapes.sheetTopRadius)
        ),
        elevation = ChoomElevationTokens(
            cardBorderWidth = animDp(target.elevation.cardBorderWidth),
            emphasizedBorderWidth = animDp(target.elevation.emphasizedBorderWidth),
            buttonBorderWidth = animDp(target.elevation.buttonBorderWidth),
            inputBorderWidth = animDp(target.elevation.inputBorderWidth),
            dividerWidth = animDp(target.elevation.dividerWidth),
            shadowSmallOffset = animDp(target.elevation.shadowSmallOffset),
            shadowMediumOffset = animDp(target.elevation.shadowMediumOffset),
            shadowLargeOffset = animDp(target.elevation.shadowLargeOffset),
            usesHardShadow = target.elevation.usesHardShadow,
            usesAmbientGlow = target.elevation.usesAmbientGlow
        )
    )
}

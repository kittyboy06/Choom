package com.choom.app.core.design.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.lerp

/**
 * Single-driver token transition replacing 44 parallel state animations.
 * Interpolates only color tokens smoothly over 220ms and snaps discrete geometry
 * once cleanly to maintain 60fps during theme changes and cover color adaptation.
 */
@Composable
fun animateChoomTokens(
    target: ChoomTokens,
    reducedMotion: Boolean
): ChoomTokens {
    if (reducedMotion) return target

    var fromTokens by remember { mutableStateOf(target) }
    var toTokens by remember { mutableStateOf(target) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(target) {
        if (target != toTokens) {
            fromTokens = lerpColorTokens(fromTokens, toTokens, progress.value)
            toTokens = target
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
            )
        }
    }

    return remember(fromTokens, toTokens, progress.value) {
        if (progress.value >= 0.999f) {
            toTokens
        } else {
            lerpColorTokens(fromTokens, toTokens, progress.value)
        }
    }
}

private fun lerpColorTokens(
    from: ChoomTokens,
    to: ChoomTokens,
    fraction: Float
): ChoomTokens {
    val t = fraction.coerceIn(0f, 1f)
    val a = from.colors
    val b = to.colors
    return ChoomTokens(
        themeId = to.themeId,
        isDark = to.isDark,
        colors = ChoomColorTokens(
            background = lerp(a.background, b.background, t),
            backgroundDeep = lerp(a.backgroundDeep, b.backgroundDeep, t),
            surface = lerp(a.surface, b.surface, t),
            surfaceAlt = lerp(a.surfaceAlt, b.surfaceAlt, t),
            surfaceRaised = lerp(a.surfaceRaised, b.surfaceRaised, t),
            textPrimary = lerp(a.textPrimary, b.textPrimary, t),
            textSecondary = lerp(a.textSecondary, b.textSecondary, t),
            textSubtle = lerp(a.textSubtle, b.textSubtle, t),
            actionPrimary = lerp(a.actionPrimary, b.actionPrimary, t),
            onActionPrimary = lerp(a.onActionPrimary, b.onActionPrimary, t),
            actionSecondary = lerp(a.actionSecondary, b.actionSecondary, t),
            onActionSecondary = lerp(a.onActionSecondary, b.onActionSecondary, t),
            tertiary = lerp(a.tertiary, b.tertiary, t),
            onTertiary = lerp(a.onTertiary, b.onTertiary, t),
            focus = lerp(a.focus, b.focus, t),
            border = lerp(a.border, b.border, t),
            borderStrong = lerp(a.borderStrong, b.borderStrong, t),
            divider = lerp(a.divider, b.divider, t),
            selected = lerp(a.selected, b.selected, t),
            onSelected = lerp(a.onSelected, b.onSelected, t),
            success = lerp(a.success, b.success, t),
            warning = lerp(a.warning, b.warning, t),
            error = lerp(a.error, b.error, t),
            disabled = lerp(a.disabled, b.disabled, t),
            disabledText = lerp(a.disabledText, b.disabledText, t),
            scrim = lerp(a.scrim, b.scrim, t),
            artworkAmbientPrimary = lerp(a.artworkAmbientPrimary, b.artworkAmbientPrimary, t),
            artworkAmbientSecondary = lerp(a.artworkAmbientSecondary, b.artworkAmbientSecondary, t)
        ),
        shapes = to.shapes,
        elevation = to.elevation
    )
}

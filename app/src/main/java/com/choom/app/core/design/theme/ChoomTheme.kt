package com.choom.app.core.design.theme

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.choom.app.core.design.theme.cyberpunk.CyberpunkTokens
import com.choom.app.core.design.theme.neo.NeoBrutalismTokens

val LocalChoomTokens = staticCompositionLocalOf { NeoBrutalismTokens }
val LocalChoomThemeId = staticCompositionLocalOf { ThemeId.NEO_BRUTALISM }
val LocalReducedMotion = staticCompositionLocalOf { false }
val LocalPlayingBackground = staticCompositionLocalOf { NeoBrutalismTokens.colors.background }

object ChoomTheme {
    val tokens: ChoomTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalChoomTokens.current

    val themeId: ThemeId
        @Composable
        @ReadOnlyComposable
        get() = LocalChoomThemeId.current

    val reducedMotion: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalReducedMotion.current

    val playingBackground: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalPlayingBackground.current
}

fun tokensFor(themeId: ThemeId): ChoomTokens = when (themeId) {
    ThemeId.NEO_BRUTALISM -> NeoBrutalismTokens
    ThemeId.CYBERPUNK -> CyberpunkTokens
}

@Composable
fun ChoomTheme(
    themeId: ThemeId = ThemeId.NEO_BRUTALISM,
    coverAccent: CoverThemeAccent? = null,
    reducedMotionOverride: Boolean? = null,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemReducedMotion = reducedMotionOverride ?: remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    val baseTokens = tokensFor(themeId)
    val targetTokens = remember(baseTokens, coverAccent) {
        if (themeId == ThemeId.NEO_BRUTALISM && coverAccent != null) {
            baseTokens.copy(
                colors = baseTokens.colors.copy(
                    actionPrimary = coverAccent.actionPrimary,
                    onActionPrimary = coverAccent.onActionPrimary,
                    selected = coverAccent.actionPrimary,
                    onSelected = coverAccent.onActionPrimary,
                    artworkAmbientPrimary = coverAccent.actionPrimary,
                    artworkAmbientSecondary = coverAccent.secondaryAccent
                )
            )
        } else {
            baseTokens
        }
    }

    val animatedTokens = animateChoomTokens(
        target = targetTokens,
        reducedMotion = systemReducedMotion
    )

    val targetPlayingBg = if (themeId == ThemeId.NEO_BRUTALISM && coverAccent != null) {
        coverAccent.playingBackground
    } else {
        targetTokens.colors.background
    }
    val playingBackground by animateColorAsState(
        targetValue = targetPlayingBg,
        animationSpec = tween(
            durationMillis = if (systemReducedMotion) 0 else 220,
            easing = FastOutSlowInEasing
        ),
        label = "playing_bg"
    )

    val colorScheme = if (animatedTokens.isDark) {
        darkColorScheme(
            primary = animatedTokens.colors.actionPrimary,
            onPrimary = animatedTokens.colors.onActionPrimary,
            secondary = animatedTokens.colors.actionSecondary,
            onSecondary = animatedTokens.colors.onActionSecondary,
            tertiary = animatedTokens.colors.tertiary,
            onTertiary = animatedTokens.colors.onTertiary,
            background = animatedTokens.colors.background,
            onBackground = animatedTokens.colors.textPrimary,
            surface = animatedTokens.colors.surface,
            onSurface = animatedTokens.colors.textPrimary,
            surfaceVariant = animatedTokens.colors.surfaceAlt,
            onSurfaceVariant = animatedTokens.colors.textSecondary,
            outline = animatedTokens.colors.border,
            outlineVariant = animatedTokens.colors.divider,
            error = animatedTokens.colors.error,
            onError = animatedTokens.colors.backgroundDeep
        )
    } else {
        lightColorScheme(
            primary = animatedTokens.colors.actionPrimary,
            onPrimary = animatedTokens.colors.onActionPrimary,
            secondary = animatedTokens.colors.actionSecondary,
            onSecondary = animatedTokens.colors.onActionSecondary,
            tertiary = animatedTokens.colors.tertiary,
            onTertiary = animatedTokens.colors.onTertiary,
            background = animatedTokens.colors.background,
            onBackground = animatedTokens.colors.textPrimary,
            surface = animatedTokens.colors.surface,
            onSurface = animatedTokens.colors.textPrimary,
            surfaceVariant = animatedTokens.colors.surfaceAlt,
            onSurfaceVariant = animatedTokens.colors.textSecondary,
            outline = animatedTokens.colors.border,
            outlineVariant = animatedTokens.colors.divider,
            error = animatedTokens.colors.error,
            onError = animatedTokens.colors.surface
        )
    }

    val shapes = remember(themeId) {
        val t = baseTokens.shapes
        Shapes(
            extraSmall = RoundedCornerShape(t.chipRadius),
            small = RoundedCornerShape(t.buttonRadius),
            medium = RoundedCornerShape(t.cardRadius),
            large = RoundedCornerShape(t.largeCardRadius),
            extraLarge = RoundedCornerShape(t.sheetTopRadius)
        )
    }
    val typography = remember(themeId) { choomTypography(themeId) }

    CompositionLocalProvider(
        LocalChoomTokens provides animatedTokens,
        LocalChoomThemeId provides themeId,
        LocalReducedMotion provides systemReducedMotion,
        LocalPlayingBackground provides playingBackground
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}

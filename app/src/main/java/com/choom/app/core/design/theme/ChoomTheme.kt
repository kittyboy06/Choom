package com.choom.app.core.design.theme

import android.provider.Settings
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.choom.app.core.design.theme.cyberpunk.CyberpunkTokens
import com.choom.app.core.design.theme.neo.NeoBrutalismTokens

val LocalChoomTokens = staticCompositionLocalOf { CyberpunkTokens }
val LocalChoomThemeId = staticCompositionLocalOf { ThemeId.CYBERPUNK }
val LocalReducedMotion = staticCompositionLocalOf { false }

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
}

fun tokensFor(themeId: ThemeId): ChoomTokens = when (themeId) {
    ThemeId.NEO_BRUTALISM -> NeoBrutalismTokens
    ThemeId.CYBERPUNK -> CyberpunkTokens
}

@Composable
fun ChoomTheme(
    themeId: ThemeId = ThemeId.CYBERPUNK,
    reducedMotionOverride: Boolean? = null,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemReducedMotion = reducedMotionOverride ?: runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    }.getOrDefault(false)

    val targetTokens = tokensFor(themeId)
    val animatedTokens = animateChoomTokens(
        target = targetTokens,
        reducedMotion = systemReducedMotion
    )

    val colorScheme = if (targetTokens.isDark) {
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

    val shapes = Shapes(
        extraSmall = RoundedCornerShape(animatedTokens.shapes.chipRadius),
        small = RoundedCornerShape(animatedTokens.shapes.buttonRadius),
        medium = RoundedCornerShape(animatedTokens.shapes.cardRadius),
        large = RoundedCornerShape(animatedTokens.shapes.largeCardRadius),
        extraLarge = RoundedCornerShape(animatedTokens.shapes.sheetTopRadius)
    )

    CompositionLocalProvider(
        LocalChoomTokens provides animatedTokens,
        LocalChoomThemeId provides themeId,
        LocalReducedMotion provides systemReducedMotion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = choomTypography(themeId),
            shapes = shapes,
            content = content
        )
    }
}

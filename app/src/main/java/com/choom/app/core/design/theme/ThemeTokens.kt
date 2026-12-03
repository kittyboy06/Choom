package com.choom.app.core.design.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class ChoomColorTokens(
    val background: Color,
    val backgroundDeep: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val surfaceRaised: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textSubtle: Color,
    val actionPrimary: Color,
    val onActionPrimary: Color,
    val actionSecondary: Color,
    val onActionSecondary: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val focus: Color,
    val border: Color,
    val borderStrong: Color,
    val divider: Color,
    val selected: Color,
    val onSelected: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val disabled: Color,
    val disabledText: Color,
    val scrim: Color,
    val artworkAmbientPrimary: Color,
    val artworkAmbientSecondary: Color
)

@Immutable
data class ChoomShapeTokens(
    val largeCardRadius: Dp,
    val cardRadius: Dp,
    val buttonRadius: Dp,
    val inputRadius: Dp,
    val chipRadius: Dp,
    val dialogRadius: Dp,
    val artworkRadius: Dp,
    val sheetTopRadius: Dp
)

@Immutable
data class ChoomElevationTokens(
    val cardBorderWidth: Dp,
    val emphasizedBorderWidth: Dp,
    val buttonBorderWidth: Dp,
    val inputBorderWidth: Dp,
    val dividerWidth: Dp,
    val shadowSmallOffset: Dp,
    val shadowMediumOffset: Dp,
    val shadowLargeOffset: Dp,
    val usesHardShadow: Boolean,
    val usesAmbientGlow: Boolean
)

@Immutable
data class ChoomTokens(
    val themeId: ThemeId,
    val isDark: Boolean,
    val colors: ChoomColorTokens,
    val shapes: ChoomShapeTokens,
    val elevation: ChoomElevationTokens
)

object ChoomSpacing {
    val space0: Dp = 0.dp
    val space1: Dp = 4.dp
    val space2: Dp = 8.dp
    val space3: Dp = 12.dp
    val space4: Dp = 16.dp
    val space5: Dp = 20.dp
    val space6: Dp = 24.dp
    val space8: Dp = 32.dp
    val space10: Dp = 40.dp
    val space12: Dp = 48.dp
}

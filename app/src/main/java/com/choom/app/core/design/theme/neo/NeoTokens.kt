package com.choom.app.core.design.theme.neo

import androidx.compose.ui.unit.dp
import com.choom.app.core.design.theme.ChoomColorTokens
import com.choom.app.core.design.theme.ChoomElevationTokens
import com.choom.app.core.design.theme.ChoomShapeTokens
import com.choom.app.core.design.theme.ChoomTokens
import com.choom.app.core.design.theme.ThemeId

val NeoBrutalismTokens = ChoomTokens(
    themeId = ThemeId.NEO_BRUTALISM,
    isDark = false,
    colors = ChoomColorTokens(
        background = NeoColors.Canvas,
        backgroundDeep = NeoColors.SurfaceAlt,
        surface = NeoColors.Surface,
        surfaceAlt = NeoColors.SurfaceAlt,
        surfaceRaised = NeoColors.Surface,
        textPrimary = NeoColors.Ink,
        textSecondary = NeoColors.InkMuted,
        textSubtle = NeoColors.InkMuted,
        actionPrimary = NeoColors.Primary,
        onActionPrimary = NeoColors.Ink,
        actionSecondary = NeoColors.Secondary,
        onActionSecondary = NeoColors.Ink,
        tertiary = NeoColors.Tertiary,
        onTertiary = NeoColors.Ink,
        focus = NeoColors.AccentCool,
        border = NeoColors.Border,
        borderStrong = NeoColors.Ink,
        divider = NeoColors.Divider,
        selected = NeoColors.Primary,
        onSelected = NeoColors.Ink,
        success = NeoColors.Success,
        warning = NeoColors.Warning,
        error = NeoColors.Error,
        disabled = NeoColors.Disabled,
        disabledText = NeoColors.DisabledText,
        scrim = NeoColors.Scrim,
        artworkAmbientPrimary = NeoColors.Secondary,
        artworkAmbientSecondary = NeoColors.AccentBlue
    ),
    shapes = ChoomShapeTokens(
        largeCardRadius = 12.dp,
        cardRadius = 8.dp,
        buttonRadius = 6.dp,
        inputRadius = 6.dp,
        chipRadius = 6.dp,
        dialogRadius = 10.dp,
        artworkRadius = 8.dp,
        sheetTopRadius = 14.dp
    ),
    elevation = ChoomElevationTokens(
        cardBorderWidth = 2.dp,
        emphasizedBorderWidth = 3.dp,
        buttonBorderWidth = 2.dp,
        inputBorderWidth = 2.dp,
        dividerWidth = 1.dp,
        shadowSmallOffset = 2.dp,
        shadowMediumOffset = 4.dp,
        shadowLargeOffset = 6.dp,
        usesHardShadow = true,
        usesAmbientGlow = false
    )
)

package com.choom.app.core.design.theme.cyberpunk

import androidx.compose.ui.unit.dp
import com.choom.app.core.design.theme.ChoomColorTokens
import com.choom.app.core.design.theme.ChoomElevationTokens
import com.choom.app.core.design.theme.ChoomShapeTokens
import com.choom.app.core.design.theme.ChoomTokens
import com.choom.app.core.design.theme.ThemeId

val CyberpunkTokens = ChoomTokens(
    themeId = ThemeId.CYBERPUNK,
    isDark = true,
    colors = ChoomColorTokens(
        background = CyberColors.Canvas,
        backgroundDeep = CyberColors.Void,
        surface = CyberColors.Surface,
        surfaceAlt = CyberColors.SurfaceAlt,
        surfaceRaised = CyberColors.SurfaceRaised,
        textPrimary = CyberColors.Text,
        textSecondary = CyberColors.TextMuted,
        textSubtle = CyberColors.TextSubtle,
        actionPrimary = CyberColors.Cyan,
        onActionPrimary = CyberColors.Void,
        actionSecondary = CyberColors.Magenta,
        onActionSecondary = CyberColors.Text,
        tertiary = CyberColors.Yellow,
        onTertiary = CyberColors.Void,
        focus = CyberColors.Cyan,
        border = CyberColors.Border,
        borderStrong = CyberColors.BorderStrong,
        divider = CyberColors.Divider,
        selected = CyberColors.SurfaceAlt,
        onSelected = CyberColors.Cyan,
        success = CyberColors.Success,
        warning = CyberColors.Warning,
        error = CyberColors.Error,
        disabled = CyberColors.Disabled,
        disabledText = CyberColors.DisabledText,
        scrim = CyberColors.Scrim,
        artworkAmbientPrimary = CyberColors.Cyan,
        artworkAmbientSecondary = CyberColors.Magenta
    ),
    shapes = ChoomShapeTokens(
        largeCardRadius = 10.dp,
        cardRadius = 8.dp,
        buttonRadius = 6.dp,
        inputRadius = 6.dp,
        chipRadius = 4.dp,
        dialogRadius = 10.dp,
        artworkRadius = 8.dp,
        sheetTopRadius = 12.dp
    ),
    elevation = ChoomElevationTokens(
        cardBorderWidth = 1.dp,
        emphasizedBorderWidth = 1.5.dp,
        buttonBorderWidth = 1.dp,
        inputBorderWidth = 1.dp,
        dividerWidth = 1.dp,
        shadowSmallOffset = 0.dp,
        shadowMediumOffset = 0.dp,
        shadowLargeOffset = 0.dp,
        usesHardShadow = false,
        usesAmbientGlow = true
    )
)

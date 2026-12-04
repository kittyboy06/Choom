package com.choom.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.choom.app.core.design.components.ChoomButton
import com.choom.app.core.design.components.ChoomButtonVariant
import com.choom.app.core.design.components.ChoomCard
import com.choom.app.core.design.components.ChoomConfirmDialog
import com.choom.app.core.design.components.ChoomFilterChip
import com.choom.app.core.design.components.ChoomIconButton
import com.choom.app.core.design.components.ChoomScanProgressCard
import com.choom.app.core.design.components.ChoomTagBadge
import com.choom.app.core.design.components.ChoomTextField
import com.choom.app.core.design.components.choomHardShadow
import com.choom.app.core.design.theme.ChoomMonoStyle
import com.choom.app.core.design.theme.ChoomSpacing
import com.choom.app.core.design.theme.ChoomTheme
import com.choom.app.core.design.theme.ThemeId
import com.choom.app.core.design.theme.tokensFor
import com.choom.app.ui.state.ChoomAppUiState

enum class SettingsSection(val title: String) {
    MENU("Settings"),
    APPEARANCE("Appearance"),
    STORAGE("Library & storage"),
    PLAYBACK("Playback & audio")
}

@Composable
fun SettingsScreen(
    state: ChoomAppUiState,
    hasAudioPermission: Boolean,
    onSelectTheme: (ThemeId) -> Unit,
    onToggleArtworkAmbience: (Boolean) -> Unit,
    onToggleScan: () -> Unit,
    onRequestAudioPermission: () -> Unit,
    onAddFolderClick: () -> Unit,
    onClearHistory: () -> Unit = {},
    onOpenAudioEffects: () -> Unit = {},
    onOpenStats: () -> Unit = {},
    onOpenBackupRestore: () -> Unit = {},
    onAddExcludedFolder: (String) -> Unit = {},
    onRemoveExcludedFolder: (String) -> Unit = {},
    hasUnrestrictedBatteryAccess: Boolean = true,
    onRequestBatteryOptimization: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens
    var activeSection by rememberSaveable { mutableStateOf(SettingsSection.MENU) }
    var showClearHistoryConfirm by remember { mutableStateOf(false) }
    var showExcludeDialog by remember { mutableStateOf(false) }

    val activeProfileName = state.audioEffects.profiles
        .firstOrNull { it.id == state.audioEffects.activeProfileId }
        ?.name ?: "Phone Speaker"
    val eqSummary = if (state.audioEffects.bypassEnabled) "EQ Bypassed" else activeProfileName
    val totalMinutes = (state.totalListeningMs / 60_000L).coerceAtLeast(0L)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.colors.background),
        contentPadding = PaddingValues(
            start = ChoomSpacing.space4,
            end = ChoomSpacing.space4,
            top = ChoomSpacing.space4,
            bottom = 112.dp
        ),
        verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
    ) {
        item {
            if (activeSection == SettingsSection.MENU) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
                ) {
                    if (onBack != null) {
                        ChoomIconButton(
                            onClick = onBack,
                            outlined = tokens.elevation.usesHardShadow
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space1)) {
                        Text(
                            text = "Settings",
                            style = MaterialTheme.typography.headlineLarge,
                            color = tokens.colors.textPrimary,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = "Organized by theme, library storage, audio, stats, and backups.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.colors.textSecondary
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
                ) {
                    ChoomIconButton(
                        onClick = { activeSection = SettingsSection.MENU },
                        outlined = tokens.elevation.usesHardShadow
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to settings"
                        )
                    }
                    Text(
                        text = activeSection.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = tokens.colors.textPrimary,
                        modifier = Modifier.semantics { heading() }
                    )
                }
            }
        }

        when (activeSection) {
            SettingsSection.MENU -> {
                item {
                    SettingsMenuRow(
                        icon = Icons.Outlined.Palette,
                        title = "Appearance",
                        subtitle = "${state.themeId.displayName} theme · Ambient framing ${if (state.artworkAmbienceEnabled) "on" else "off"}",
                        onClick = { activeSection = SettingsSection.APPEARANCE }
                    )
                }
                item {
                    val permText = if (hasAudioPermission) "Audio granted" else "Permission required"
                    SettingsMenuRow(
                        icon = Icons.Outlined.Folder,
                        title = "Library & storage",
                        subtitle = "${state.tracks.size} tracks · ${state.folders.size} sources · $permText",
                        badgeText = if (!hasAudioPermission) "Action" else null,
                        onClick = { activeSection = SettingsSection.STORAGE }
                    )
                }
                item {
                    val subtitle = buildString {
                        append(eqSummary)
                        if (!hasUnrestrictedBatteryAccess) append(" · Battery restricted")
                        append(" · Queue restore always on")
                    }
                    SettingsMenuRow(
                        icon = Icons.Outlined.Tune,
                        title = "Playback & audio effects",
                        subtitle = subtitle,
                        badgeText = if (!hasUnrestrictedBatteryAccess) "Action" else null,
                        onClick = { activeSection = SettingsSection.PLAYBACK }
                    )
                }
                item {
                    SettingsMenuRow(
                        icon = Icons.Outlined.BarChart,
                        title = "Listening statistics",
                        subtitle = "$totalMinutes min listened · ${state.topPlayedCount} played tracks · ${state.completedPlaysCount} completed",
                        onClick = onOpenStats
                    )
                }
                item {
                    SettingsMenuRow(
                        icon = Icons.Outlined.Backup,
                        title = "Backup & restore",
                        subtitle = "${state.backupFrequency.label} · ${state.lastBackupLabel}",
                        onClick = onOpenBackupRestore
                    )
                }
            }

            SettingsSection.APPEARANCE -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)) {
                        Text(
                            text = "Visual identity",
                            style = MaterialTheme.typography.headlineMedium,
                            color = tokens.colors.textPrimary
                        )
                        Text(
                            text = "Switches immediately without interrupting playback or losing queue state.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.colors.textSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
                        ) {
                            ThemeId.entries.forEach { candidate ->
                                ThemePreviewCard(
                                    targetThemeId = candidate,
                                    isSelected = state.themeId == candidate,
                                    onSelect = { onSelectTheme(candidate) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
                item {
                    ChoomCard {
                        PreferenceToggleRow(
                            title = "Artwork ambient framing",
                            subtitle = "Apply theme-specific lighting or backing plate around Now Playing artwork.",
                            checked = state.artworkAmbienceEnabled,
                            onCheckedChange = onToggleArtworkAmbience
                        )
                    }
                }
            }

            SettingsSection.STORAGE -> {
                item {
                    ChoomScanProgressCard(
                        sourceLabel = state.scanStatus.sourceLabel,
                        scannedCount = state.scanStatus.scannedCount,
                        totalCount = state.scanStatus.totalCount,
                        skippedCount = state.scanStatus.skippedCount,
                        isScanning = state.scanStatus.isScanning,
                        onCancelScan = onToggleScan
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
                    ) {
                        ChoomButton(
                            onClick = onToggleScan,
                            variant = ChoomButtonVariant.PRIMARY,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (state.scanStatus.isScanning) "Pause scan" else "Rescan library")
                        }
                        ChoomButton(
                            onClick = onAddFolderClick,
                            variant = ChoomButtonVariant.OUTLINED,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Add folder")
                        }
                    }
                }
                if (!hasAudioPermission) {
                    item {
                        ChoomCard(borderColor = tokens.colors.warning) {
                            Text(
                                text = "MediaStore audio permission required",
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(ChoomSpacing.space1))
                            Text(
                                text = "Grant audio permission so CHOOM can scan shared device music automatically.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.colors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                            ChoomButton(
                                onClick = onRequestAudioPermission,
                                variant = ChoomButtonVariant.SECONDARY,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Grant MediaStore audio permission")
                            }
                        }
                    }
                }
                item {
                    ChoomCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Excluded MediaStore folders",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.colors.textPrimary
                                )
                                Text(
                                    text = if (state.excludedFolderPatterns.isEmpty()) {
                                        "Skip ringtones, voice notes, or messaging folders by path name."
                                    } else {
                                        "Tap an exclusion chip to remove it and rescan."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.colors.textSecondary
                                )
                            }
                            ChoomButton(
                                onClick = { showExcludeDialog = true },
                                variant = ChoomButtonVariant.OUTLINED
                            ) {
                                Text("Exclude")
                            }
                        }
                        if (state.excludedFolderPatterns.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(ChoomSpacing.space2))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)) {
                                items(state.excludedFolderPatterns.toList().sorted()) { pattern ->
                                    ChoomFilterChip(
                                        label = "✕ $pattern",
                                        selected = true,
                                        onClick = { onRemoveExcludedFolder(pattern) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            SettingsSection.PLAYBACK -> {
                if (!hasUnrestrictedBatteryAccess) {
                    item {
                        ChoomCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Unrestricted battery access",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = tokens.colors.textPrimary
                                )
                                ChoomTagBadge(
                                    text = "Restricted",
                                    highlighted = false
                                )
                            }
                            Spacer(modifier = Modifier.height(ChoomSpacing.space1))
                            Text(
                                text = "Allow unrestricted battery usage so device managers do not force-stop background playback.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.colors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                            ChoomButton(
                                onClick = onRequestBatteryOptimization,
                                variant = ChoomButtonVariant.PRIMARY,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Allow unrestricted battery")
                            }
                        }
                    }
                }
                item {
                    ChoomCard {
                        Text(
                            text = "Queue restore",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.colors.textPrimary
                        )
                        Text(
                            text = "Your active queue and playback position are automatically restored on every launch.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                        ChoomButton(
                            onClick = onOpenAudioEffects,
                            variant = ChoomButtonVariant.OUTLINED,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Audio effects & EQ ($eqSummary)")
                        }
                        Spacer(modifier = Modifier.height(ChoomSpacing.space2))
                        ChoomButton(
                            onClick = { showClearHistoryConfirm = true },
                            variant = ChoomButtonVariant.OUTLINED,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Clear listening history")
                        }
                    }
                }
            }
        }
    }

    if (showClearHistoryConfirm) {
        ChoomConfirmDialog(
            title = "Clear listening history?",
            body = "Play counts, recent playback order, and listening duration stats will be reset to zero. Your library and playlists remain intact.",
            confirmLabel = "Clear history",
            isDestructive = true,
            onConfirm = {
                onClearHistory()
                showClearHistoryConfirm = false
            },
            onDismiss = { showClearHistoryConfirm = false }
        )
    }

    if (showExcludeDialog) {
        var pattern by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showExcludeDialog = false }) {
            ChoomCard(
                emphasized = true,
                backgroundColor = tokens.colors.surfaceRaised,
                cornerRadius = tokens.shapes.dialogRadius
            ) {
                Text(
                    text = "Exclude MediaStore folder",
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space2))
                Text(
                    text = "Tracks whose MediaStore path contains this text (case-insensitive) will be skipped during scans.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.colors.textSecondary
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                ChoomTextField(
                    value = pattern,
                    onValueChange = { pattern = it },
                    label = "Folder name or path fragment",
                    placeholder = "WhatsApp Audio"
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space4))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
                ) {
                    ChoomButton(
                        onClick = { showExcludeDialog = false },
                        variant = ChoomButtonVariant.OUTLINED,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    ChoomButton(
                        onClick = {
                            onAddExcludedFolder(pattern)
                            showExcludeDialog = false
                        },
                        enabled = pattern.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Exclude & scan")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    badgeText: String? = null
) {
    val tokens = ChoomTheme.tokens
    ChoomCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (tokens.isDark) tokens.colors.actionPrimary else tokens.colors.textPrimary,
                modifier = Modifier.size(24.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.colors.textPrimary
                    )
                    if (badgeText != null) {
                        ChoomTagBadge(text = badgeText, highlighted = true)
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.colors.textSecondary
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = tokens.colors.textSecondary
            )
        }
    }
}

@Composable
private fun ThemePreviewCard(
    targetThemeId: ThemeId,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val preview = tokensFor(targetThemeId)
    val activeTokens = ChoomTheme.tokens
    val shape = RoundedCornerShape(preview.shapes.cardRadius)
    val outerBorder = if (isSelected) {
        if (activeTokens.isDark) activeTokens.colors.actionPrimary else activeTokens.colors.border
    } else {
        preview.colors.border
    }

    Column(
        modifier = modifier
            .choomHardShadow(
                enabled = preview.elevation.usesHardShadow,
                offset = preview.elevation.shadowSmallOffset,
                cornerRadius = preview.shapes.cardRadius,
                shadowColor = preview.colors.border
            )
            .clip(shape)
            .background(preview.colors.background, shape)
            .border(
                width = if (isSelected) 2.5.dp else preview.elevation.cardBorderWidth,
                color = outerBorder,
                shape = shape
            )
            .clickable(onClick = onSelect)
            .semantics { selected = isSelected }
            .padding(ChoomSpacing.space3),
        verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = targetThemeId.displayName,
                style = MaterialTheme.typography.titleMedium,
                color = preview.colors.textPrimary
            )
            if (isSelected) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Active theme",
                    tint = if (preview.isDark) preview.colors.actionPrimary else preview.colors.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Sample track row preview using actual theme tokens
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(preview.shapes.buttonRadius))
                .background(preview.colors.selected)
                .border(
                    width = preview.elevation.dividerWidth,
                    color = if (preview.isDark) preview.colors.actionPrimary else preview.colors.border,
                    shape = RoundedCornerShape(preview.shapes.buttonRadius)
                )
                .padding(ChoomSpacing.space2),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.GraphicEq,
                contentDescription = null,
                tint = preview.colors.onSelected,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(ChoomSpacing.space2))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Midnight Signal",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (preview.isDark) preview.colors.textPrimary else preview.colors.onSelected
                )
                Text(
                    text = "03:42 · FLAC",
                    style = ChoomMonoStyle,
                    color = if (preview.isDark) preview.colors.textSecondary else preview.colors.onSelected
                )
            }
        }

        // Sample primary & secondary button swatches
        Row(horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .clip(RoundedCornerShape(preview.shapes.buttonRadius))
                    .background(preview.colors.actionPrimary)
                    .border(
                        width = preview.elevation.buttonBorderWidth,
                        color = preview.colors.border,
                        shape = RoundedCornerShape(preview.shapes.buttonRadius)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Play",
                    style = MaterialTheme.typography.labelSmall,
                    color = preview.colors.onActionPrimary
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .clip(RoundedCornerShape(preview.shapes.buttonRadius))
                    .background(preview.colors.surface)
                    .border(
                        width = preview.elevation.buttonBorderWidth,
                        color = preview.colors.border,
                        shape = RoundedCornerShape(preview.shapes.buttonRadius)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Queue",
                    style = MaterialTheme.typography.labelSmall,
                    color = preview.colors.textPrimary
                )
            }
        }

        ChoomTagBadge(
            text = if (isSelected) "Active" else "Preview",
            highlighted = isSelected
        )
    }
}

@Composable
private fun PreferenceToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = ChoomTheme.tokens
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = ChoomSpacing.space3)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = tokens.colors.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.colors.textSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

package com.choom.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.choom.app.core.design.components.ChoomButton
import com.choom.app.core.design.components.ChoomButtonVariant
import com.choom.app.core.design.components.ChoomCard
import com.choom.app.core.design.components.ChoomEmptyStateCard
import com.choom.app.core.design.components.ChoomFilterChip
import com.choom.app.core.design.components.ChoomIconButton
import com.choom.app.core.design.components.ChoomTagBadge
import com.choom.app.core.design.theme.ChoomMonoStyle
import com.choom.app.core.design.theme.ChoomSpacing
import com.choom.app.core.design.theme.ChoomTheme
import com.choom.app.ui.state.ChoomAppUiState
import java.util.Locale

@Composable
fun AudioEffectsScreen(
    state: ChoomAppUiState,
    onBack: () -> Unit,
    onSetBypass: (Boolean) -> Unit,
    onSetAutoRoute: (Boolean) -> Unit,
    onSelectProfile: (String) -> Unit,
    onSelectPreset: (Int) -> Unit,
    onUpdateBandLevel: (Int, Int) -> Unit,
    onSetBassBoost: (Int) -> Unit,
    onResetProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens
    val effects = state.audioEffects
    val activeProfile = effects.profiles.firstOrNull { it.id == effects.activeProfileId }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.colors.background),
        contentPadding = PaddingValues(ChoomSpacing.space4),
        verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space4)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
            ) {
                ChoomIconButton(onClick = onBack, outlined = tokens.elevation.usesHardShadow) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Audio effects & profiles",
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.colors.textPrimary,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = effects.routeStatusNote,
                        style = ChoomMonoStyle,
                        color = tokens.colors.textSecondary
                    )
                }
            }
        }

        // Active output route & master bypass
        item {
            ChoomCard(emphasized = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Headphones,
                            contentDescription = null,
                            tint = tokens.colors.actionPrimary
                        )
                        Column {
                            Text(
                                text = state.outputRouteLabel,
                                style = MaterialTheme.typography.titleLarge,
                                color = tokens.colors.textPrimary
                            )
                            Text(
                                text = if (effects.isSessionAttached) {
                                    "Audio session #${effects.audioSessionId}"
                                } else {
                                    "No active playback session yet"
                                },
                                style = ChoomMonoStyle,
                                color = tokens.colors.textSecondary
                            )
                        }
                    }
                    ChoomTagBadge(
                        text = if (effects.bypassEnabled) "BYPASSED" else (activeProfile?.name ?: "ACTIVE"),
                        highlighted = !effects.bypassEnabled
                    )
                }

                Spacer(modifier = Modifier.height(ChoomSpacing.space3))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Master bypass",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.colors.textPrimary
                        )
                        Text(
                            text = "Restores completely unprocessed audio output immediately.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.colors.textSecondary
                        )
                    }
                    Switch(
                        checked = effects.bypassEnabled,
                        onCheckedChange = onSetBypass
                    )
                }

                Spacer(modifier = Modifier.height(ChoomSpacing.space3))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-apply on output change",
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.colors.textPrimary
                        )
                        Text(
                            text = "Switches profile automatically when connecting headphones, Bluetooth, or USB DAC.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.colors.textSecondary
                        )
                    }
                    Switch(
                        checked = effects.autoApplyOnRouteChange,
                        onCheckedChange = onSetAutoRoute
                    )
                }
            }
        }

        // Output profiles selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)) {
                Text(
                    text = "Output profiles",
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.colors.textPrimary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)) {
                    items(effects.profiles, key = { it.id }) { profile ->
                        ChoomFilterChip(
                            label = profile.name,
                            selected = effects.activeProfileId == profile.id,
                            onClick = { onSelectProfile(profile.id) }
                        )
                    }
                }
            }
        }

        // Equalizer section (capability-aware)
        item {
            ChoomCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.GraphicEq, contentDescription = null, tint = tokens.colors.actionSecondary)
                        Text(
                            text = "Equalizer",
                            style = MaterialTheme.typography.titleLarge,
                            color = tokens.colors.textPrimary
                        )
                    }
                    ChoomButton(
                        onClick = onResetProfile,
                        variant = ChoomButtonVariant.OUTLINED
                    ) {
                        Text("Reset profile")
                    }
                }

                Spacer(modifier = Modifier.height(ChoomSpacing.space2))

                if (!effects.equalizerSupported) {
                    ChoomEmptyStateCard(
                        title = "Equalizer unavailable",
                        description = effects.equalizerUnavailableReason
                            ?: "Device audio output does not expose equalizer controls on this session."
                    )
                } else {
                    if (effects.presets.isNotEmpty()) {
                        Text(
                            text = "Hardware presets",
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(ChoomSpacing.space2))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)) {
                            itemsIndexed(effects.presets) { idx, name ->
                                ChoomFilterChip(
                                    label = name,
                                    selected = effects.selectedPresetIndex == idx,
                                    onClick = { if (!effects.bypassEnabled) onSelectPreset(idx) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(ChoomSpacing.space3))
                    }

                    val (minMb, maxMb) = effects.bandLevelRangeMb
                    val minFloat = minMb.toFloat()
                    val maxFloat = maxMb.coerceAtLeast(minMb + 1).toFloat()

                    Column(verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)) {
                        for (bandIdx in 0 until effects.bandCount) {
                            val freqHz = effects.bandCenterFreqHz.getOrElse(bandIdx) { 0 }
                            val levelMb = effects.bandLevelsMb.getOrElse(bandIdx) { 0 }
                            val freqLabel = if (freqHz >= 1000) {
                                String.format(Locale.US, "%.1f kHz", freqHz / 1000.0)
                            } else {
                                "$freqHz Hz"
                            }
                            val dbLabel = String.format(Locale.US, "%+.1f dB", levelMb / 100.0)

                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = freqLabel,
                                        style = ChoomMonoStyle,
                                        color = tokens.colors.textPrimary
                                    )
                                    Text(
                                        text = dbLabel,
                                        style = ChoomMonoStyle,
                                        color = tokens.colors.actionPrimary
                                    )
                                }
                                Slider(
                                    value = levelMb.toFloat().coerceIn(minFloat, maxFloat),
                                    onValueChange = { onUpdateBandLevel(bandIdx, it.toInt()) },
                                    valueRange = minFloat..maxFloat,
                                    enabled = !effects.bypassEnabled,
                                    colors = SliderDefaults.colors(
                                        thumbColor = tokens.colors.actionPrimary,
                                        activeTrackColor = tokens.colors.actionPrimary,
                                        inactiveTrackColor = tokens.colors.surfaceAlt
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bass boost section (capability-aware)
        item {
            ChoomCard {
                Text(
                    text = "Bass enhancement",
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space2))
                if (!effects.bassBoostSupported) {
                    Text(
                        text = effects.bassBoostUnavailableReason
                            ?: "Bass enhancement is unavailable on this audio route.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.colors.textSecondary
                    )
                } else {
                    val percent = (effects.bassBoostStrength / 10f).toInt()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Intensity",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.colors.textSecondary
                        )
                        Text(
                            text = "$percent%",
                            style = ChoomMonoStyle,
                            color = tokens.colors.actionPrimary
                        )
                    }
                    Slider(
                        value = effects.bassBoostStrength.toFloat(),
                        onValueChange = { onSetBassBoost(it.toInt()) },
                        valueRange = 0f..1000f,
                        enabled = !effects.bypassEnabled,
                        colors = SliderDefaults.colors(
                            thumbColor = tokens.colors.actionSecondary,
                            activeTrackColor = tokens.colors.actionSecondary,
                            inactiveTrackColor = tokens.colors.surfaceAlt
                        )
                    )
                }
            }
        }
    }
}

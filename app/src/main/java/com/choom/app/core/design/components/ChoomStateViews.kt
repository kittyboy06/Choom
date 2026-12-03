package com.choom.app.core.design.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.choom.app.core.design.theme.ChoomMonoStyle
import com.choom.app.core.design.theme.ChoomSpacing
import com.choom.app.core.design.theme.ChoomTheme

@Composable
fun ChoomEmptyStateCard(
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens
    ChoomCard(
        emphasized = true,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(ChoomSpacing.space2),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
        ) {
            Icon(
                imageVector = Icons.Outlined.LibraryMusic,
                contentDescription = null,
                tint = if (tokens.isDark) tokens.colors.actionPrimary else tokens.colors.textPrimary,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = tokens.colors.textPrimary
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.colors.textSecondary
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(ChoomSpacing.space2))
                ChoomButton(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun ChoomScanProgressCard(
    sourceLabel: String,
    scannedCount: Int,
    totalCount: Int,
    skippedCount: Int,
    isScanning: Boolean,
    onCancelScan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens
    val progress = if (totalCount > 0) scannedCount.toFloat() / totalCount else 0f

    ChoomCard(
        emphasized = true,
        backgroundColor = if (tokens.isDark) tokens.colors.surfaceRaised else tokens.colors.surface,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isScanning) "Scanning $sourceLabel" else "Last scan · $sourceLabel",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.colors.textPrimary
            )
            Text(
                text = "$scannedCount / $totalCount",
                style = ChoomMonoStyle,
                color = if (tokens.isDark) tokens.colors.actionPrimary else tokens.colors.textPrimary
            )
        }
        Spacer(modifier = Modifier.height(ChoomSpacing.space3))
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(if (tokens.isDark) 4.dp else 8.dp),
            color = tokens.colors.actionPrimary,
            trackColor = tokens.colors.surfaceAlt
        )
        Spacer(modifier = Modifier.height(ChoomSpacing.space2))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (skippedCount > 0) "$skippedCount skipped or unreadable" else "No skipped files",
                style = ChoomMonoStyle,
                color = if (skippedCount > 0) tokens.colors.warning else tokens.colors.textSecondary
            )
            if (isScanning) {
                ChoomButton(
                    onClick = onCancelScan,
                    variant = ChoomButtonVariant.OUTLINED
                ) {
                    Text("Pause")
                }
            }
        }
    }
}

@Composable
fun ChoomErrorBanner(
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens
    ChoomCard(
        borderColor = tokens.colors.error,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = tokens.colors.error
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space1)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.colors.error
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.colors.textSecondary
                )
                if (actionLabel != null && onAction != null) {
                    Spacer(modifier = Modifier.height(ChoomSpacing.space1))
                    ChoomButton(
                        onClick = onAction,
                        variant = ChoomButtonVariant.OUTLINED
                    ) {
                        Text(actionLabel)
                    }
                }
            }
        }
    }
}

package com.choom.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.choom.app.core.design.components.ChoomButton
import com.choom.app.core.design.components.ChoomButtonVariant
import com.choom.app.core.design.components.ChoomCard
import com.choom.app.core.design.components.ChoomTagBadge
import com.choom.app.core.design.theme.ChoomSpacing
import com.choom.app.core.design.theme.ChoomTheme
import com.choom.app.core.design.theme.ThemeId

@Composable
fun OnboardingScreen(
    selectedThemeId: ThemeId,
    hasAudioPermission: Boolean,
    onSelectTheme: (ThemeId) -> Unit,
    onRequestAudioPermission: () -> Unit,
    onAddFolderClick: () -> Unit,
    onContinueToLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = ChoomTheme.tokens
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.colors.background)
            .verticalScroll(rememberScrollState())
            .padding(ChoomSpacing.space5),
        verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space4)
    ) {
        Spacer(modifier = Modifier.height(ChoomSpacing.space2))
        Text(
            text = "CHOOM",
            style = MaterialTheme.typography.displayLarge,
            color = tokens.colors.textPrimary,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = "Your music. Your space.",
            style = MaterialTheme.typography.headlineMedium,
            color = tokens.colors.textSecondary
        )
        Text(
            text = "CHOOM plays local audio stored on your phone, SD card, or supported USB drives. Everything stays offline with no account required.",
            style = MaterialTheme.typography.bodyLarge,
            color = tokens.colors.textPrimary
        )

        ChoomCard(emphasized = true) {
            Text(
                text = "Choose your visual identity",
                style = MaterialTheme.typography.titleLarge,
                color = tokens.colors.textPrimary
            )
            Spacer(modifier = Modifier.height(ChoomSpacing.space1))
            Text(
                text = "You can switch themes anytime in Settings without interrupting playback.",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.colors.textSecondary
            )
            Spacer(modifier = Modifier.height(ChoomSpacing.space3))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
            ) {
                ThemeId.entries.forEach { theme ->
                    val isSelected = theme == selectedThemeId
                    ChoomButton(
                        onClick = { onSelectTheme(theme) },
                        variant = if (isSelected) ChoomButtonVariant.PRIMARY else ChoomButtonVariant.OUTLINED,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(theme.displayName)
                    }
                }
            }
        }

        ChoomCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Local storage access",
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.colors.textPrimary
                )
                ChoomTagBadge(
                    text = if (hasAudioPermission) "Granted" else "Optional",
                    highlighted = hasAudioPermission
                )
            }
            Spacer(modifier = Modifier.height(ChoomSpacing.space2))
            Text(
                text = "Media permission indexes shared audio automatically. Or select specific folders via the Android document picker.",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.colors.textSecondary
            )
            Spacer(modifier = Modifier.height(ChoomSpacing.space3))
            if (!hasAudioPermission) {
                ChoomButton(
                    onClick = onRequestAudioPermission,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.LockOpen, contentDescription = null)
                    Text("Grant audio access")
                }
                Spacer(modifier = Modifier.height(ChoomSpacing.space2))
            }
            ChoomButton(
                onClick = onAddFolderClick,
                variant = ChoomButtonVariant.OUTLINED,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.FolderOpen, contentDescription = null)
                Text("Select music folder")
            }
        }

        ChoomButton(
            onClick = onContinueToLibrary,
            variant = if (hasAudioPermission) ChoomButtonVariant.PRIMARY else ChoomButtonVariant.SECONDARY,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Continue to library")
        }
    }
}

package com.choom.app.core.design.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import com.choom.app.core.design.theme.ChoomSpacing
import com.choom.app.core.design.theme.ChoomTheme

@Composable
fun ChoomConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    dismissLabel: String = "Cancel",
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = ChoomTheme.tokens

    Dialog(onDismissRequest = onDismiss) {
        ChoomCard(
            emphasized = true,
            backgroundColor = tokens.colors.surfaceRaised,
            cornerRadius = tokens.shapes.dialogRadius
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (isDestructive) tokens.colors.error else tokens.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space2))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.colors.textSecondary
                )
                Spacer(modifier = Modifier.height(ChoomSpacing.space5))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space3)
                ) {
                    ChoomButton(
                        onClick = onDismiss,
                        variant = ChoomButtonVariant.OUTLINED,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(dismissLabel)
                    }
                    ChoomButton(
                        onClick = onConfirm,
                        variant = if (isDestructive) {
                            ChoomButtonVariant.DESTRUCTIVE
                        } else {
                            ChoomButtonVariant.PRIMARY
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(confirmLabel)
                    }
                }
            }
        }
    }
}

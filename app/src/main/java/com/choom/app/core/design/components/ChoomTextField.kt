package com.choom.app.core.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import com.choom.app.core.design.theme.ChoomSpacing
import com.choom.app.core.design.theme.ChoomTheme

@Composable
fun ChoomTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "",
    helperText: String? = null,
    errorText: String? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val tokens = ChoomTheme.tokens
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val shape = RoundedCornerShape(tokens.shapes.inputRadius)
    val bgColor = when {
        !enabled -> tokens.colors.disabled
        isFocused && !tokens.isDark -> tokens.colors.surface
        isFocused && tokens.isDark -> tokens.colors.surfaceRaised
        else -> tokens.colors.surface
    }
    val borderColor = when {
        errorText != null -> tokens.colors.error
        isFocused -> tokens.colors.focus
        else -> tokens.colors.border
    }
    val borderWidth = if (isFocused || errorText != null) {
        2.dp
    } else {
        tokens.elevation.inputBorderWidth
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ChoomSpacing.space1)
    ) {
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) tokens.colors.textPrimary else tokens.colors.disabledText
            )
        }

        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = singleLine,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = if (enabled) tokens.colors.textPrimary else tokens.colors.disabledText
            ),
            cursorBrush = SolidColor(tokens.colors.focus),
            interactionSource = interactionSource,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .choomHardShadow(
                            enabled = tokens.elevation.usesHardShadow && isFocused,
                            offset = tokens.elevation.shadowSmallOffset,
                            cornerRadius = tokens.shapes.inputRadius,
                            shadowColor = tokens.colors.border
                        )
                        .clip(shape)
                        .background(bgColor, shape)
                        .border(borderWidth, borderColor, shape)
                        .padding(horizontal = ChoomSpacing.space3, vertical = ChoomSpacing.space2),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
                ) {
                    if (leadingIcon != null) leadingIcon()
                    Box(modifier = Modifier.weight(1f)) {
                        if (value.isEmpty() && placeholder.isNotEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyLarge,
                                color = tokens.colors.textSubtle
                            )
                        }
                        innerTextField()
                    }
                    if (trailingIcon != null) trailingIcon()
                }
            }
        )

        if (errorText != null) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.colors.error
            )
        } else if (helperText != null) {
            Text(
                text = helperText,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.colors.textSecondary
            )
        }
    }
}

package com.choom.app.core.design.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.choom.app.core.design.theme.ChoomSpacing
import com.choom.app.core.design.theme.ChoomTheme

/**
 * Simple flat CHOOM mark + wordmark following unslop rules:
 * - Zero gradients, glow, blur, or decorative container tiles
 * - Single solid mark fill paired with restrained Space Grotesk SemiBold wordmark
 */
@Composable
fun ChoomBrandMark(
    modifier: Modifier = Modifier,
    markSize: Dp = 20.dp,
    fontSize: TextUnit = 18.sp,
    showWordmark: Boolean = true
) {
    val tokens = ChoomTheme.tokens
    val markColor: Color = if (tokens.isDark) {
        tokens.colors.actionPrimary
    } else {
        tokens.colors.textPrimary
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ChoomSpacing.space2)
    ) {
        Canvas(modifier = Modifier.size(markSize)) {
            val s = size.minDimension / 24f

            val housing = Path().apply {
                moveTo(4f * s, 2f * s)
                lineTo(22f * s, 2f * s)
                lineTo(22f * s, 6.5f * s)
                lineTo(6.5f * s, 6.5f * s)
                lineTo(6.5f * s, 17.5f * s)
                lineTo(22f * s, 17.5f * s)
                lineTo(22f * s, 22f * s)
                lineTo(4f * s, 22f * s)
                lineTo(2f * s, 20f * s)
                lineTo(2f * s, 4f * s)
                close()
            }
            drawPath(path = housing, color = markColor)

            val wedge = Path().apply {
                moveTo(11f * s, 8.5f * s)
                lineTo(19f * s, 12f * s)
                lineTo(11f * s, 15.5f * s)
                close()
            }
            drawPath(path = wedge, color = markColor)
        }

        if (showWordmark) {
            Text(
                text = "CHOOM",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = fontSize,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.3).sp
                ),
                color = tokens.colors.textPrimary,
                modifier = Modifier.semantics { heading() }
            )
        }
    }
}

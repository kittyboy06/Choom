package com.choom.app.core.design.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.choom.app.core.design.components.AlbumArtCache
import com.choom.app.core.design.theme.neo.NeoColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

data class CoverThemeAccent(
    val actionPrimary: Color,
    val onActionPrimary: Color,
    val secondaryAccent: Color,
    val playingBackground: Color
)

object CoverColorExtractor {
    private val cache = LruCache<String, CoverThemeAccent>(64)

    suspend fun extractAdjacentAccent(
        context: Context,
        artworkUri: String?,
        artworkSeed: Int
    ): CoverThemeAccent {
        val cacheKey = "${artworkUri.orEmpty()}#$artworkSeed"
        synchronized(cache) { cache.get(cacheKey) }?.let { return it }

        val computed = withContext(Dispatchers.Default) {
            val bitmap = if (!artworkUri.isNullOrBlank()) {
                AlbumArtCache.getCached(artworkUri, 512) ?: AlbumArtCache.loadOrNull(context, artworkUri, 128)
            } else {
                null
            }
            val dominant = bitmap?.let { sampleDominantColor(it) } ?: seedFallbackColor(artworkSeed)
            computeAdjacentAccent(dominant)
        }
        synchronized(cache) { cache.put(cacheKey, computed) }
        return computed
    }

    internal fun sampleDominantColor(imageBitmap: ImageBitmap): Color? = runCatching {
        val src = imageBitmap.asAndroidBitmap()
        val scaled = Bitmap.createScaledBitmap(src, 24, 24, true)
        val pixels = IntArray(24 * 24)
        scaled.getPixels(pixels, 0, 24, 0, 0, 24, 24)
        if (scaled !== src) scaled.recycle()

        val hsv = FloatArray(3)
        var bestScore = -1f
        var bestColor: Int? = null
        for (px in pixels) {
            if (AndroidColor.alpha(px) < 128) continue
            AndroidColor.colorToHSV(px, hsv)
            val saturation = hsv[1]
            val value = hsv[2]
            // Prefer chromatic pixels over near-black or washed-out whites
            if (value < 0.14f || (value > 0.94f && saturation < 0.12f)) continue
            val vibrancyScore = saturation * 2.2f + (1f - abs(value - 0.58f))
            if (vibrancyScore > bestScore) {
                bestScore = vibrancyScore
                bestColor = px
            }
        }
        bestColor?.let { Color(it) }
    }.getOrNull()

    internal fun computeAdjacentAccent(sourceColor: Color): CoverThemeAccent {
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(sourceColor.toArgb(), hsv)
        val baseHue = hsv[0]
        val baseSat = hsv[1]

        // Shift hue by +35 degrees for an adjacent harmonious color (clamping grayscale onto Neo primary)
        val adjacentHue = if (baseSat < 0.10f) {
            48f // Keep neutral covers crisp with signature Neo-Brutalist yellow-amber adjacent tone
        } else {
            (baseHue + 35f) % 360f
        }
        val secondaryHue = (adjacentHue + 28f) % 360f

        val accentSat = if (baseSat < 0.10f) 0.72f else baseSat.coerceIn(0.48f, 0.84f)
        val accentVal = hsv[2].coerceIn(0.76f, 0.96f)
        val actionPrimary = Color(AndroidColor.HSVToColor(floatArrayOf(adjacentHue, accentSat, accentVal)))
        val secondary = Color(AndroidColor.HSVToColor(floatArrayOf(secondaryHue, (accentSat * 0.9f).coerceIn(0.42f, 0.80f), 0.92f)))

        // High-contrast ink selection for crisp Neo-Brutalism legibility
        val inkContrast = contrastRatio(actionPrimary, NeoColors.Ink)
        val whiteContrast = contrastRatio(actionPrimary, Color.White)
        val onActionPrimary = if (inkContrast >= whiteContrast) NeoColors.Ink else Color.White

        val bgSat = (accentSat * 0.24f).coerceIn(0.11f, 0.22f)
        val playingBackground = Color(AndroidColor.HSVToColor(floatArrayOf(adjacentHue, bgSat, 0.96f)))

        return CoverThemeAccent(
            actionPrimary = actionPrimary,
            onActionPrimary = onActionPrimary,
            secondaryAccent = secondary,
            playingBackground = playingBackground
        )
    }

    internal fun seedFallbackColor(seed: Int): Color {
        val palette = listOf(
            Color(0xFFFF684A),
            Color(0xFF6D63E8),
            Color(0xFF00B8A9),
            Color(0xFFFFC145),
            Color(0xFFE84A7F),
            Color(0xFF4CA8FF)
        )
        return palette[abs(seed) % palette.size]
    }

    private fun contrastRatio(a: Color, b: Color): Float {
        val l1 = a.luminance()
        val l2 = b.luminance()
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05f) / (darker + 0.05f)
    }
}

package com.choom.app.core.design.components

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * In-memory bounded LRU cache for decoded embedded album cover images.
 * Falls back cleanly to null (letting [ChoomArtwork] render procedural cover art)
 * when a track has no embedded picture or is unreadable.
 */
object AlbumArtCache {
    private val cache = LruCache<String, ImageBitmap>(72)

    fun getCached(uriString: String?, maxSizePx: Int = 512): ImageBitmap? {
        if (uriString.isNullOrBlank()) return null
        val key = cacheKey(uriString, maxSizePx)
        return synchronized(cache) { cache.get(key) }
    }

    suspend fun loadOrNull(
        context: Context,
        uriString: String?,
        maxSizePx: Int = 512
    ): ImageBitmap? {
        if (uriString.isNullOrBlank()) return null
        val key = cacheKey(uriString, maxSizePx)
        synchronized(cache) { cache.get(key) }?.let { return it }

        return withContext(Dispatchers.IO) {
            val decoded = decodeEmbeddedPicture(context, uriString, maxSizePx)
            if (decoded != null) {
                synchronized(cache) { cache.put(key, decoded) }
            }
            decoded
        }
    }

    fun decodeEmbeddedPicture(
        context: Context,
        uriString: String,
        maxSizePx: Int
    ): ImageBitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, Uri.parse(uriString))
            val bytes = retriever.embeddedPicture ?: return null
            decodeSampledBitmap(bytes, maxSizePx)
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    internal fun decodeSampledBitmap(bytes: ByteArray, maxSizePx: Int): ImageBitmap? {
        if (!hasSupportedImageSignature(bytes)) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val rawW = bounds.outWidth
        val rawH = bounds.outHeight
        if (rawW <= 0 || rawH <= 0) return null

        val sample = calculateInSampleSize(rawW, rawH, maxSizePx)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)?.asImageBitmap()
    }

    internal fun calculateInSampleSize(rawW: Int, rawH: Int, maxSizePx: Int): Int {
        var sample = 1
        val target = maxSizePx.coerceAtLeast(64)
        while ((rawW / sample) > target * 2 || (rawH / sample) > target * 2) {
            sample *= 2
        }
        return sample
    }

    internal fun hasSupportedImageSignature(bytes: ByteArray): Boolean {
        if (bytes.size < 4) return false
        // JPEG (FF D8 FF), PNG (89 50 4E 47), GIF (47 49 46 38), BMP (42 4D), WebP (RIFF...WEBP)
        val isJpeg = (bytes[0].toInt() and 0xFF) == 0xFF && (bytes[1].toInt() and 0xFF) == 0xD8
        val isPng = (bytes[0].toInt() and 0xFF) == 0x89 && bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()
        val isGif = bytes[0] == 'G'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte()
        val isBmp = bytes[0] == 'B'.code.toByte() && bytes[1] == 'M'.code.toByte()
        val isWebp = bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() &&
            bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte()
        return isJpeg || isPng || isGif || isBmp || isWebp
    }

    private fun cacheKey(uriString: String, maxSizePx: Int): String = "$uriString@$maxSizePx"
}

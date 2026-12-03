package com.choom.app.library

import java.util.Locale

/**
 * Supported Phase 0/1 audio formats per docs/engineering/phase-0-foundation-design.md:
 * MP3, FLAC, M4A/AAC, OGG/Opus, WAV.
 */
object AudioFormatSupport {

    private val supportedExtensions = setOf(
        "mp3",
        "flac",
        "m4a",
        "aac",
        "ogg",
        "oga",
        "opus",
        "wav",
        "wave"
    )

    private val supportedMimeTypes = setOf(
        "audio/mpeg",
        "audio/mp3",
        "audio/flac",
        "audio/x-flac",
        "audio/mp4",
        "audio/m4a",
        "audio/aac",
        "audio/aacp",
        "audio/ogg",
        "audio/opus",
        "application/ogg",
        "audio/wav",
        "audio/x-wav",
        "audio/vnd.wave"
    )

    fun isSupportedAudio(mimeType: String?, displayName: String?): Boolean {
        val normalizedMime = mimeType?.lowercase(Locale.ROOT)?.substringBefore(';')?.trim()
        if (normalizedMime != null) {
            if (normalizedMime in supportedMimeTypes) return true
            if (!normalizedMime.startsWith("audio/") && normalizedMime != "application/octet-stream") {
                return false
            }
        }
        val ext = displayName
            ?.substringAfterLast('.', missingDelimiterValue = "")
            ?.lowercase(Locale.ROOT)
            ?.trim()
            .orEmpty()
        return ext in supportedExtensions
    }

    fun deriveCodecLabel(mimeType: String?, displayName: String?): String {
        val mime = mimeType?.lowercase(Locale.ROOT).orEmpty()
        val ext = displayName?.substringAfterLast('.', "")?.lowercase(Locale.ROOT).orEmpty()
        return when {
            mime.contains("flac") || ext == "flac" -> "FLAC"
            mime.contains("opus") || ext == "opus" -> "OPUS"
            mime.contains("ogg") || ext == "ogg" || ext == "oga" -> "OGG"
            mime.contains("mp4") || ext == "m4a" -> "M4A"
            mime.contains("aac") || ext == "aac" -> "AAC"
            mime.contains("wav") || ext == "wav" || ext == "wave" -> "WAV"
            mime.contains("mpeg") || mime.contains("mp3") || ext == "mp3" -> "MP3"
            else -> ext.uppercase(Locale.ROOT).ifBlank { "AUDIO" }
        }
    }

    fun resolveDisplayTitle(rawTitle: String?, displayName: String): String {
        val trimmed = rawTitle?.trim().orEmpty()
        if (trimmed.isNotEmpty() && trimmed != "<unknown>") return trimmed
        val withoutExt = displayName.substringBeforeLast('.', missingDelimiterValue = displayName).trim()
        return withoutExt.ifEmpty { displayName }
    }

    fun parseTrackNumber(raw: String?): Int? {
        if (raw.isNullOrBlank()) return null
        val leading = raw.trim().substringBefore('/').trim()
        val parsed = leading.toIntOrNull() ?: return null
        return if (parsed > 0) parsed else null
    }

    fun formatDuration(durationMs: Long): String {
        val totalSec = (durationMs / 1000L).coerceAtLeast(0L)
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return if (hours > 0L) {
            "$hours:${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
        } else {
            "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
        }
    }
}

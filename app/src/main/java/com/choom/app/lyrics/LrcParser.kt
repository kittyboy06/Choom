package com.choom.app.lyrics

import com.choom.app.core.database.entity.LyricsFormat
import com.choom.app.core.database.entity.LyricsSource
import com.choom.app.library.AudioFormatSupport
import com.choom.app.ui.model.UiLyricLine

sealed interface ParsedLyrics {
    data object Empty : ParsedLyrics

    data class Timed(
        val lines: List<UiLyricLine>,
        val source: LyricsSource,
        val malformedLineCount: Int = 0
    ) : ParsedLyrics

    data class Plain(
        val lines: List<String>,
        val source: LyricsSource,
        val malformedLineCount: Int = 0
    ) : ParsedLyrics
}

object LrcParser {

    private val timestampRegex = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val offsetTagRegex = Regex("""^\[offset:\s*([+-]?\d+)\s*]$""", RegexOption.IGNORE_CASE)
    private val metadataTagRegex = Regex("""^\[[a-zA-Z]+:.*]$""")

    fun parse(
        rawContent: String?,
        source: LyricsSource = LyricsSource.APP_MANAGED
    ): ParsedLyrics {
        if (rawContent.isNullOrBlank()) return ParsedLyrics.Empty

        val cleaned = rawContent.removePrefix("\uFEFF")
        val rawLines = cleaned.lines()

        var offsetMs = 0L
        var malformedCount = 0
        val timedEntries = mutableListOf<UiLyricLine>()
        val plainFallbackLines = mutableListOf<String>()

        for (rawLine in rawLines) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) continue

            val offsetMatch = offsetTagRegex.matchEntire(trimmed)
            if (offsetMatch != null) {
                offsetMs = offsetMatch.groupValues[1].toLongOrNull() ?: 0L
                continue
            }

            val matches = timestampRegex.findAll(trimmed).toList()
            if (matches.isNotEmpty()) {
                val lyricText = trimmed.replace(timestampRegex, "").trim()
                if (lyricText.isEmpty()) continue
                for (match in matches) {
                    val mins = match.groupValues[1].toLongOrNull() ?: continue
                    val secs = match.groupValues[2].toLongOrNull() ?: continue
                    val fracStr = match.groupValues[3]
                    val fracMs = when (fracStr.length) {
                        0 -> 0L
                        1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                        2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                        else -> fracStr.take(3).toLongOrNull() ?: 0L
                    }
                    if (secs >= 60L) {
                        malformedCount++
                        continue
                    }
                    val adjustedMs = (mins * 60_000L + secs * 1_000L + fracMs + offsetMs).coerceAtLeast(0L)
                    timedEntries.add(
                        UiLyricLine(
                            timestampMs = adjustedMs,
                            timestampLabel = AudioFormatSupport.formatDuration(adjustedMs),
                            text = lyricText
                        )
                    )
                }
            } else if (metadataTagRegex.matches(trimmed)) {
                // Standard LRC metadata tag such as [ti:...], [ar:...], [al:...]
                continue
            } else {
                if (trimmed.startsWith("[") && trimmed.contains("]")) {
                    malformedCount++
                } else {
                    plainFallbackLines.add(trimmed)
                }
            }
        }

        return when {
            timedEntries.isNotEmpty() -> ParsedLyrics.Timed(
                lines = timedEntries.sortedBy { it.timestampMs },
                source = source,
                malformedLineCount = malformedCount
            )
            plainFallbackLines.isNotEmpty() -> ParsedLyrics.Plain(
                lines = plainFallbackLines,
                source = source,
                malformedLineCount = malformedCount
            )
            else -> ParsedLyrics.Empty
        }
    }

    fun detectFormat(rawContent: String): LyricsFormat =
        when (parse(rawContent)) {
            is ParsedLyrics.Timed -> LyricsFormat.TIMED_LRC
            else -> LyricsFormat.PLAIN
        }
}

package com.choom.app.lyrics

import android.content.Context
import android.net.Uri
import com.choom.app.core.database.entity.LyricsSource
import com.choom.app.library.AudioFormatSupport
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class ExtractedEmbeddedLyrics(
    val rawText: String,
    val source: LyricsSource = LyricsSource.EMBEDDED
)

/**
 * Reads embedded lyrics from local audio containers (MP3/ID3v2 USLT & SYLT,
 * FLAC Vorbis comments, OGG/Opus Vorbis comments, and MP4/M4A ©lyr atom)
 * without decoding the audio stream.
 */
@Singleton
class EmbeddedLyricsExtractor @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun extract(uri: Uri, mimeType: String? = null, displayName: String? = null): ExtractedEmbeddedLyrics? {
        val codec = AudioFormatSupport.deriveCodecLabel(mimeType, displayName ?: uri.lastPathSegment)
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                extractFromStream(BufferedInputStream(stream), codec)
            }
        }.getOrNull()
    }

    internal fun extractFromStream(
        input: InputStream,
        codecHint: String
    ): ExtractedEmbeddedLyrics? {
        val header = ByteArray(12)
        val headerRead = readFully(input, header, 0, 12)
        if (headerRead < 4) return null

        // Prepend the 12-byte peek so format parsers can stream cleanly from byte 0
        val combined = java.io.SequenceInputStream(
            java.io.ByteArrayInputStream(header, 0, headerRead),
            input
        )

        val raw = when {
            headerRead >= 3 && header[0] == 'I'.code.toByte() && header[1] == 'D'.code.toByte() && header[2] == '3'.code.toByte() ->
                parseId3v2Lyrics(combined)
            headerRead >= 4 && header[0] == 'f'.code.toByte() && header[1] == 'L'.code.toByte() && header[2] == 'a'.code.toByte() && header[3] == 'C'.code.toByte() ->
                parseFlacLyrics(combined)
            headerRead >= 4 && header[0] == 'O'.code.toByte() && header[1] == 'g'.code.toByte() && header[2] == 'g'.code.toByte() && header[3] == 'S'.code.toByte() ->
                parseOggVorbisCommentsLyrics(combined)
            headerRead >= 8 && header[4] == 'f'.code.toByte() && header[5] == 't'.code.toByte() && header[6] == 'y'.code.toByte() && header[7] == 'p'.code.toByte() ->
                parseMp4Lyrics(combined)
            codecHint == "MP3" -> parseId3v2Lyrics(combined)
            codecHint == "FLAC" -> parseFlacLyrics(combined)
            codecHint == "M4A" || codecHint == "AAC" -> parseMp4Lyrics(combined)
            codecHint == "OGG" || codecHint == "OPUS" -> parseOggVorbisCommentsLyrics(combined)
            else -> null
        }

        return raw?.trim()?.takeIf { it.isNotEmpty() }?.let { ExtractedEmbeddedLyrics(it) }
    }

    internal fun parseId3v2Lyrics(input: InputStream): String? {
        val header = ByteArray(10)
        if (readFully(input, header, 0, 10) < 10) return null
        if (header[0] != 'I'.code.toByte() || header[1] != 'D'.code.toByte() || header[2] != '3'.code.toByte()) {
            return null
        }
        val majorVersion = header[3].toInt() and 0xFF
        val flags = header[5].toInt() and 0xFF
        val tagSize = decodeSynchsafeInt(header, 6).coerceAtMost(MAX_TAG_READ_BYTES)
        if (tagSize <= 0) return null

        val tagBytes = ByteArray(tagSize)
        val actualRead = readFully(input, tagBytes, 0, tagSize)
        if (actualRead <= 0) return null

        var offset = 0
        // Skip extended header if present (bit 6)
        if ((flags and 0x40) != 0 && actualRead >= 4) {
            val extSize = if (majorVersion >= 4) decodeSynchsafeInt(tagBytes, 0) else readIntBE(tagBytes, 0)
            offset += extSize.coerceAtLeast(0)
        }

        var usltText: String? = null
        var syltText: String? = null

        if (majorVersion == 2) {
            while (offset + 6 <= actualRead) {
                val frameId = String(tagBytes, offset, 3, StandardCharsets.ISO_8859_1)
                if (tagBytes[offset].toInt() == 0) break
                val frameSize = ((tagBytes[offset + 3].toInt() and 0xFF) shl 16) or
                    ((tagBytes[offset + 4].toInt() and 0xFF) shl 8) or
                    (tagBytes[offset + 5].toInt() and 0xFF)
                offset += 6
                if (frameSize <= 0 || offset + frameSize > actualRead) break
                val payload = tagBytes.copyOfRange(offset, offset + frameSize)
                offset += frameSize
                when (frameId) {
                    "ULT" -> if (usltText == null) usltText = decodeUsltPayload(payload)
                    "SLT" -> if (syltText == null) syltText = decodeSyltPayload(payload)
                }
            }
        } else {
            while (offset + 10 <= actualRead) {
                if (tagBytes[offset].toInt() == 0) break
                val frameId = String(tagBytes, offset, 4, StandardCharsets.ISO_8859_1)
                val frameSize = if (majorVersion >= 4) {
                    decodeSynchsafeInt(tagBytes, offset + 4)
                } else {
                    readIntBE(tagBytes, offset + 4)
                }
                val frameFlags = ((tagBytes[offset + 8].toInt() and 0xFF) shl 8) or
                    (tagBytes[offset + 9].toInt() and 0xFF)
                offset += 10
                if (frameSize <= 0 || offset + frameSize > actualRead) break

                val rawPayload = tagBytes.copyOfRange(offset, offset + frameSize)
                offset += frameSize

                val payload = if (majorVersion >= 4 && (frameFlags and 0x0002) != 0) {
                    removeUnsynchronization(rawPayload)
                } else {
                    rawPayload
                }

                when (frameId) {
                    "USLT" -> if (usltText == null) usltText = decodeUsltPayload(payload)
                    "SYLT" -> if (syltText == null) syltText = decodeSyltPayload(payload)
                }
            }
        }

        return syltText ?: usltText
    }

    private fun decodeUsltPayload(payload: ByteArray): String? {
        if (payload.size < 5) return null
        val encoding = payload[0].toInt() and 0xFF
        // Bytes 1..3 are language, byte 4+ is null-terminated descriptor followed by lyrics
        var idx = 4
        idx = skipNullTerminated(payload, idx, encoding)
        if (idx >= payload.size) return null
        return decodeId3Text(payload, idx, payload.size - idx, encoding)
            .replace("\u0000", "")
            .trim()
            .takeIf { it.isNotEmpty() }
    }

    private fun decodeSyltPayload(payload: ByteArray): String? {
        if (payload.size < 7) return null
        val encoding = payload[0].toInt() and 0xFF
        // Bytes 1..3: language, byte 4: timestamp format (2 = milliseconds), byte 5: content type
        val timestampFormat = payload[4].toInt() and 0xFF
        if (timestampFormat != 2) return null

        var idx = skipNullTerminated(payload, 6, encoding)
        val lines = mutableListOf<String>()
        while (idx < payload.size) {
            val textEnd = findNullTerminatorStart(payload, idx, encoding)
            val lineText = if (textEnd > idx) {
                decodeId3Text(payload, idx, textEnd - idx, encoding).trim()
            } else {
                ""
            }
            val tsStart = skipNullTerminated(payload, idx, encoding)
            if (tsStart + 4 > payload.size) break
            val ms = readIntBE(payload, tsStart).toLong() and 0xFFFFFFFFL
            idx = tsStart + 4
            if (lineText.isNotEmpty()) {
                val mins = ms / 60_000L
                val secs = (ms % 60_000L) / 1_000L
                val centis = (ms % 1_000L) / 10L
                val tag = "[${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}.${centis.toString().padStart(2, '0')}]"
                lines.add("$tag$lineText")
            }
        }
        return lines.joinToString("\n").takeIf { it.isNotEmpty() }
    }

    internal fun parseFlacLyrics(input: InputStream): String? {
        val magic = ByteArray(4)
        if (readFully(input, magic, 0, 4) < 4) return null
        if (String(magic, StandardCharsets.ISO_8859_1) != "fLaC") return null

        var isLast = false
        while (!isLast) {
            val blockHeader = ByteArray(4)
            if (readFully(input, blockHeader, 0, 4) < 4) return null
            val firstByte = blockHeader[0].toInt() and 0xFF
            isLast = (firstByte and 0x80) != 0
            val blockType = firstByte and 0x7F
            val length = ((blockHeader[1].toInt() and 0xFF) shl 16) or
                ((blockHeader[2].toInt() and 0xFF) shl 8) or
                (blockHeader[3].toInt() and 0xFF)

            if (blockType == 4 && length in 8..MAX_TAG_READ_BYTES) {
                val commentBytes = ByteArray(length)
                if (readFully(input, commentBytes, 0, length) < length) return null
                return parseVorbisCommentBlock(commentBytes, 0)
            } else {
                if (!skipFully(input, length.toLong())) return null
            }
        }
        return null
    }

    internal fun parseOggVorbisCommentsLyrics(input: InputStream): String? {
        val buffer = readUpTo(input, MAX_OGG_SCAN_BYTES)
        val vorbisMarker = byteArrayOf(0x03, 'v'.code.toByte(), 'o'.code.toByte(), 'r'.code.toByte(), 'b'.code.toByte(), 'i'.code.toByte(), 's'.code.toByte())
        val opusMarker = "OpusTags".toByteArray(StandardCharsets.US_ASCII)

        val vorbisOffset = indexOfBytes(buffer, vorbisMarker)
        if (vorbisOffset >= 0) {
            return parseVorbisCommentBlock(buffer, vorbisOffset + vorbisMarker.size)
        }
        val opusOffset = indexOfBytes(buffer, opusMarker)
        if (opusOffset >= 0) {
            return parseVorbisCommentBlock(buffer, opusOffset + opusMarker.size)
        }
        return null
    }

    private fun parseVorbisCommentBlock(data: ByteArray, startOffset: Int): String? {
        var offset = startOffset
        if (offset + 4 > data.size) return null
        val vendorLen = readIntLE(data, offset)
        offset += 4
        if (vendorLen < 0 || offset + vendorLen + 4 > data.size) return null
        offset += vendorLen

        val commentCount = readIntLE(data, offset).coerceAtMost(2000)
        offset += 4
        var plainCandidate: String? = null

        for (i in 0 until commentCount) {
            if (offset + 4 > data.size) break
            val len = readIntLE(data, offset)
            offset += 4
            if (len < 0 || offset + len > data.size) break
            val entry = String(data, offset, len, StandardCharsets.UTF_8)
            offset += len

            val eqIdx = entry.indexOf('=')
            if (eqIdx <= 0) continue
            val key = entry.substring(0, eqIdx).uppercase(Locale.ROOT)
            val value = entry.substring(eqIdx + 1).trim()
            if (value.isEmpty()) continue

            when (key) {
                "SYNCEDLYRICS", "LYRICS" -> return value
                "UNSYNCEDLYRICS", "USLT" -> if (plainCandidate == null) plainCandidate = value
            }
        }
        return plainCandidate
    }

    internal fun parseMp4Lyrics(input: InputStream): String? {
        // Read container metadata atoms while skipping mdat payloads
        val moovPayload = findMp4MoovBox(input) ?: return null
        return searchMp4BoxesForLyrics(moovPayload, 0, moovPayload.size)
    }

    private fun findMp4MoovBox(input: InputStream): ByteArray? {
        val header = ByteArray(8)
        while (readFully(input, header, 0, 8) == 8) {
            var size = (readIntBE(header, 0).toLong() and 0xFFFFFFFFL)
            val type = String(header, 4, 4, StandardCharsets.ISO_8859_1)
            var headerBytes = 8L
            if (size == 1L) {
                val ext = ByteArray(8)
                if (readFully(input, ext, 0, 8) < 8) return null
                size = readLongBE(ext, 0)
                headerBytes = 16L
            } else if (size == 0L) {
                return null
            }
            val payloadSize = size - headerBytes
            if (payloadSize < 0) return null

            if (type == "moov" && payloadSize <= MAX_TAG_READ_BYTES) {
                val bytes = ByteArray(payloadSize.toInt())
                val read = readFully(input, bytes, 0, bytes.size)
                return if (read > 0) bytes.copyOf(read) else null
            } else {
                if (!skipFully(input, payloadSize)) return null
            }
        }
        return null
    }

    private fun searchMp4BoxesForLyrics(data: ByteArray, start: Int, end: Int): String? {
        var offset = start
        while (offset + 8 <= end) {
            val size = readIntBE(data, offset).toLong() and 0xFFFFFFFFL
            if (size < 8 || offset + size > end) break
            val typeBytes = data.copyOfRange(offset + 4, offset + 8)
            val type = String(typeBytes, StandardCharsets.ISO_8859_1)
            val boxEnd = (offset + size).toInt()
            val payloadStart = offset + 8

            // Check for ©lyr (0xA9, 'l', 'y', 'r')
            if (typeBytes[0] == 0xA9.toByte() &&
                typeBytes[1] == 'l'.code.toByte() &&
                typeBytes[2] == 'y'.code.toByte() &&
                typeBytes[3] == 'r'.code.toByte()
            ) {
                return extractMp4DataAtom(data, payloadStart, boxEnd)
            }

            when (type) {
                "udta", "ilst" -> {
                    searchMp4BoxesForLyrics(data, payloadStart, boxEnd)?.let { return it }
                }
                "meta" -> {
                    // FullBox has 4-byte version/flags before child atoms
                    if (payloadStart + 4 <= boxEnd) {
                        searchMp4BoxesForLyrics(data, payloadStart + 4, boxEnd)?.let { return it }
                    }
                }
            }
            offset = boxEnd
        }
        return null
    }

    private fun extractMp4DataAtom(data: ByteArray, start: Int, end: Int): String? {
        var offset = start
        while (offset + 8 <= end) {
            val size = readIntBE(data, offset).toLong() and 0xFFFFFFFFL
            if (size < 8 || offset + size > end) break
            val type = String(data, offset + 4, 4, StandardCharsets.ISO_8859_1)
            val boxEnd = (offset + size).toInt()
            if (type == "data" && offset + 16 <= boxEnd) {
                val typeIndicator = readIntBE(data, offset + 8) and 0x00FFFFFF
                val charset = if (typeIndicator == 2) StandardCharsets.UTF_16BE else StandardCharsets.UTF_8
                return String(data, offset + 16, boxEnd - (offset + 16), charset)
                    .trim()
                    .takeIf { it.isNotEmpty() }
            }
            offset = boxEnd
        }
        return null
    }

    private fun skipNullTerminated(bytes: ByteArray, start: Int, encoding: Int): Int {
        val termEnd = findNullTerminatorStart(bytes, start, encoding)
        return if (encoding == 1 || encoding == 2) {
            (termEnd + 2).coerceAtMost(bytes.size)
        } else {
            (termEnd + 1).coerceAtMost(bytes.size)
        }
    }

    private fun findNullTerminatorStart(bytes: ByteArray, start: Int, encoding: Int): Int {
        if (encoding == 1 || encoding == 2) {
            var i = start
            while (i + 1 < bytes.size) {
                if (bytes[i].toInt() == 0 && bytes[i + 1].toInt() == 0) return i
                i += 2
            }
            return bytes.size
        } else {
            var i = start
            while (i < bytes.size) {
                if (bytes[i].toInt() == 0) return i
                i++
            }
            return bytes.size
        }
    }

    private fun decodeId3Text(bytes: ByteArray, offset: Int, length: Int, encoding: Int): String {
        val charset: Charset = when (encoding) {
            1 -> StandardCharsets.UTF_16
            2 -> StandardCharsets.UTF_16BE
            3 -> StandardCharsets.UTF_8
            else -> StandardCharsets.ISO_8859_1
        }
        return String(bytes, offset, length, charset)
    }

    private fun removeUnsynchronization(bytes: ByteArray): ByteArray {
        val out = ByteArrayOutputStream(bytes.size)
        var i = 0
        while (i < bytes.size) {
            out.write(bytes[i].toInt())
            if (bytes[i] == 0xFF.toByte() && i + 1 < bytes.size && bytes[i + 1].toInt() == 0) {
                i += 2
            } else {
                i++
            }
        }
        return out.toByteArray()
    }

    private fun decodeSynchsafeInt(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0x7F) shl 21) or
            ((bytes[offset + 1].toInt() and 0x7F) shl 14) or
            ((bytes[offset + 2].toInt() and 0x7F) shl 7) or
            (bytes[offset + 3].toInt() and 0x7F)

    private fun readIntBE(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0xFF) shl 24) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
            (bytes[offset + 3].toInt() and 0xFF)

    private fun readLongBE(bytes: ByteArray, offset: Int): Long {
        var result = 0L
        for (i in 0 until 8) {
            result = (result shl 8) or (bytes[offset + i].toLong() and 0xFFL)
        }
        return result
    }

    private fun readIntLE(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 3].toInt() and 0xFF) shl 24)

    private fun readFully(input: InputStream, dest: ByteArray, offset: Int, length: Int): Int {
        var total = 0
        while (total < length) {
            val read = input.read(dest, offset + total, length - total)
            if (read <= 0) break
            total += read
        }
        return total
    }

    private fun skipFully(input: InputStream, bytesToSkip: Long): Boolean {
        var remaining = bytesToSkip
        while (remaining > 0L) {
            val skipped = input.skip(remaining)
            if (skipped > 0L) {
                remaining -= skipped
            } else {
                val b = input.read()
                if (b < 0) return false
                remaining--
            }
        }
        return true
    }

    private fun readUpTo(input: InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var remaining = maxBytes
        while (remaining > 0) {
            val read = input.read(buf, 0, minOf(buf.size, remaining))
            if (read <= 0) break
            out.write(buf, 0, read)
            remaining -= read
        }
        return out.toByteArray()
    }

    private fun indexOfBytes(haystack: ByteArray, needle: ByteArray): Int {
        if (needle.isEmpty() || haystack.size < needle.size) return -1
        outer@ for (i in 0..(haystack.size - needle.size)) {
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return i
        }
        return -1
    }

    companion object {
        private const val MAX_TAG_READ_BYTES = 4 * 1024 * 1024
        private const val MAX_OGG_SCAN_BYTES = 256 * 1024
    }
}

package com.choom.app.metadata

import android.app.RecoverableSecurityException
import android.content.Context
import android.content.IntentSender
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.choom.app.core.di.IoDispatcher
import com.choom.app.library.AudioFormatSupport
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.CRC32
import javax.inject.Inject
import javax.inject.Singleton

data class EditableMetadataFields(
    val title: String,
    val artist: String?,
    val album: String?,
    val albumArtist: String?,
    val trackNumber: Int?,
    val year: Int?,
    val discNumber: Int? = null
)

data class MetadataFormatSupport(
    val codec: String,
    val embeddedWriteSupported: Boolean,
    val writableFields: Set<String>,
    val note: String
)

data class FieldWriteVerification(
    val field: String,
    val expected: String?,
    val actual: String?,
    val verified: Boolean
)

sealed interface MetadataWriteOutcome {
    data class Verified(
        val fieldResults: List<FieldWriteVerification>,
        val audioPayloadPreserved: Boolean
    ) : MetadataWriteOutcome

    data class NeedsWritePermission(
        val intentSender: IntentSender,
        val message: String
    ) : MetadataWriteOutcome

    data class Unsupported(
        val message: String
    ) : MetadataWriteOutcome

    data class Failed(
        val message: String,
        val originalFileIntact: Boolean,
        val recoveryInstruction: String? = null
    ) : MetadataWriteOutcome
}

@Singleton
class EmbeddedMetadataWriter @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {
    fun capabilityFor(mimeType: String?, filePathOrName: String?): MetadataFormatSupport {
        val codec = AudioFormatSupport.deriveCodecLabel(mimeType, filePathOrName)
        return when (codec) {
            "MP3" -> MetadataFormatSupport(
                codec = codec,
                embeddedWriteSupported = true,
                writableFields = WRITABLE_STANDARD_FIELDS,
                note = "ID3v2 embedded tags supported with backup & read-back verification."
            )
            "FLAC" -> MetadataFormatSupport(
                codec = codec,
                embeddedWriteSupported = true,
                writableFields = WRITABLE_STANDARD_FIELDS,
                note = "FLAC Vorbis comments supported with backup & read-back verification."
            )
            else -> MetadataFormatSupport(
                codec = codec,
                embeddedWriteSupported = false,
                writableFields = emptySet(),
                note = "$codec embedded container rewrites are read-only to protect audio framing. Turn off \"Write embedded tags to file\" to save a safe library-only override."
            )
        }
    }

    suspend fun writeEmbeddedTags(
        trackId: String,
        uriString: String?,
        mimeType: String?,
        filePathHint: String?,
        fields: EditableMetadataFields
    ): MetadataWriteOutcome = withContext(ioDispatcher) {
        if (fields.title.isBlank()) {
            return@withContext MetadataWriteOutcome.Failed(
                message = "Track title cannot be empty.",
                originalFileIntact = true
            )
        }
        val capability = capabilityFor(mimeType, filePathHint ?: uriString)
        if (!capability.embeddedWriteSupported) {
            return@withContext MetadataWriteOutcome.Unsupported(capability.note)
        }
        if (uriString.isNullOrBlank()) {
            return@withContext MetadataWriteOutcome.Failed(
                message = "Track has no accessible content URI.",
                originalFileIntact = true
            )
        }

        val targetUri = Uri.parse(uriString)
        val backupDir = File(context.cacheDir, "metadata_backups").apply { mkdirs() }
        val safeName = trackId.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val backupFile = File(backupDir, "$safeName.bak")
        val stagedFile = File(backupDir, "$safeName.tmp")

        try {
            val readOpened = runCatching {
                context.contentResolver.openInputStream(targetUri)?.use { input ->
                    FileOutputStream(backupFile).use { out -> input.copyTo(out, BUFFER_SIZE) }
                }
            }.getOrNull()
            if (readOpened == null || !backupFile.exists() || backupFile.length() == 0L) {
                return@withContext MetadataWriteOutcome.Failed(
                    message = "Unable to read source file before creating backup.",
                    originalFileIntact = true
                )
            }

            val transformResult = FileInputStream(backupFile).use { input ->
                FileOutputStream(stagedFile).use { output ->
                    rewriteStream(input, output, capability.codec, fields)
                }
            }

            val stagedReadBack = FileInputStream(stagedFile).use { input ->
                readTagsFromStream(input, capability.codec)
            }
            val stagedChecks = verifyFields(fields, stagedReadBack.tags)
            if (stagedChecks.any { !it.verified } ||
                stagedReadBack.payloadBytes != transformResult.payloadBytes ||
                stagedReadBack.payloadCrc32 != transformResult.payloadCrc32
            ) {
                return@withContext MetadataWriteOutcome.Failed(
                    message = "Staged tag verification failed before touching target file.",
                    originalFileIntact = true
                )
            }

            // Write staged bytes to target URI
            try {
                writeFileToUri(stagedFile, targetUri)
            } catch (sec: SecurityException) {
                val permissionIntent = resolveWritePermissionIntent(targetUri, sec)
                if (permissionIntent != null) {
                    return@withContext MetadataWriteOutcome.NeedsWritePermission(
                        intentSender = permissionIntent,
                        message = "Android requires write confirmation for this media file."
                    )
                }
                return@withContext MetadataWriteOutcome.Failed(
                    message = sec.localizedMessage ?: "Write permission denied by storage provider.",
                    originalFileIntact = true,
                    recoveryInstruction = "Enable folder write access via SAF or disable embedded file writes to use a library override."
                )
            } catch (e: Exception) {
                val restored = runCatching {
                    writeFileToUri(backupFile, targetUri)
                    true
                }.getOrDefault(false)
                return@withContext MetadataWriteOutcome.Failed(
                    message = e.localizedMessage ?: "Failed while writing updated tags.",
                    originalFileIntact = restored,
                    recoveryInstruction = if (restored) {
                        "Prior audio file was restored from backup."
                    } else {
                        "Recoverable backup preserved at ${backupFile.absolutePath}."
                    }
                )
            }

            // Read back target URI to confirm persistence and payload integrity
            val targetReadBack = runCatching {
                context.contentResolver.openInputStream(targetUri)?.use { input ->
                    readTagsFromStream(input, capability.codec)
                }
            }.getOrNull()

            if (targetReadBack == null) {
                val restored = runCatching {
                    writeFileToUri(backupFile, targetUri)
                    true
                }.getOrDefault(false)
                return@withContext MetadataWriteOutcome.Failed(
                    message = "Could not reopen target file for read-back verification.",
                    originalFileIntact = restored,
                    recoveryInstruction = if (!restored) {
                        "Recoverable backup preserved at ${backupFile.absolutePath}."
                    } else null
                )
            }

            val checks = verifyFields(fields, targetReadBack.tags)
            val payloadIntact =
                targetReadBack.payloadBytes == transformResult.payloadBytes &&
                    targetReadBack.payloadCrc32 == transformResult.payloadCrc32

            if (checks.any { !it.verified } || !payloadIntact) {
                val restored = runCatching {
                    writeFileToUri(backupFile, targetUri)
                    true
                }.getOrDefault(false)
                val failedFields = checks.filterNot { it.verified }.joinToString { it.field }
                return@withContext MetadataWriteOutcome.Failed(
                    message = if (!payloadIntact) {
                        "Audio payload checksum mismatch detected on read-back."
                    } else {
                        "Read-back verification failed for: $failedFields."
                    },
                    originalFileIntact = restored,
                    recoveryInstruction = if (restored) {
                        "Original audio file was restored automatically."
                    } else {
                        "Backup copy kept at ${backupFile.absolutePath}."
                    }
                )
            }

            refreshMediaStore(targetUri, filePathHint)
            backupFile.delete()
            stagedFile.delete()

            MetadataWriteOutcome.Verified(
                fieldResults = checks,
                audioPayloadPreserved = true
            )
        } catch (e: Exception) {
            MetadataWriteOutcome.Failed(
                message = e.localizedMessage ?: "Embedded metadata write failed.",
                originalFileIntact = true
            )
        } finally {
            stagedFile.delete()
        }
    }

    private fun writeFileToUri(source: File, targetUri: Uri) {
        val resolver = context.contentResolver
        // Prefer "rwt" or "wt" to truncate cleanly across MediaStore & SAF providers.
        val out = resolver.openOutputStream(targetUri, "rwt")
            ?: resolver.openOutputStream(targetUri, "wt")
            ?: throw IllegalStateException("Storage provider does not support writable streams.")
        out.use { output ->
            FileInputStream(source).use { input ->
                input.copyTo(output, BUFFER_SIZE)
            }
            output.flush()
        }
    }

    private fun resolveWritePermissionIntent(uri: Uri, sec: SecurityException): IntentSender? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && uri.scheme == "content") {
            val isMediaStoreUri = uri.authority?.startsWith("media") == true
            if (isMediaStoreUri) {
                return runCatching {
                    MediaStore.createWriteRequest(context.contentResolver, listOf(uri)).intentSender
                }.getOrNull()
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && sec is RecoverableSecurityException) {
            return sec.userAction.actionIntent.intentSender
        }
        return null
    }

    private fun refreshMediaStore(uri: Uri, filePathHint: String?) {
        runCatching { context.contentResolver.notifyChange(uri, null) }
        if (!filePathHint.isNullOrBlank() && filePathHint.startsWith("/")) {
            runCatching {
                MediaScannerConnection.scanFile(context, arrayOf(filePathHint), null, null)
            }
        }
    }

    internal data class TransformStats(
        val payloadBytes: Long,
        val payloadCrc32: Long
    )

    internal data class ParsedTagSnapshot(
        val tags: EditableMetadataFields,
        val payloadBytes: Long,
        val payloadCrc32: Long
    )

    internal fun rewriteStream(
        input: InputStream,
        output: OutputStream,
        codec: String,
        fields: EditableMetadataFields
    ): TransformStats = when (codec) {
        "MP3" -> rewriteMp3Stream(input, output, fields)
        "FLAC" -> rewriteFlacStream(input, output, fields)
        else -> throw UnsupportedOperationException("Unsupported embedded write codec: $codec")
    }

    internal fun readTagsFromStream(input: InputStream, codec: String): ParsedTagSnapshot = when (codec) {
        "MP3" -> readMp3Tags(input)
        "FLAC" -> readFlacTags(input)
        else -> throw UnsupportedOperationException("Unsupported codec: $codec")
    }

    internal fun verifyFields(
        expected: EditableMetadataFields,
        actual: EditableMetadataFields
    ): List<FieldWriteVerification> = listOf(
        FieldWriteVerification(
            field = "Title",
            expected = expected.title.trim(),
            actual = actual.title.trim(),
            verified = expected.title.trim() == actual.title.trim()
        ),
        FieldWriteVerification(
            field = "Artist",
            expected = expected.artist?.trim(),
            actual = actual.artist?.trim(),
            verified = (expected.artist?.trim() ?: "") == (actual.artist?.trim() ?: "")
        ),
        FieldWriteVerification(
            field = "Album",
            expected = expected.album?.trim(),
            actual = actual.album?.trim(),
            verified = (expected.album?.trim() ?: "") == (actual.album?.trim() ?: "")
        ),
        FieldWriteVerification(
            field = "Album artist",
            expected = expected.albumArtist?.trim(),
            actual = actual.albumArtist?.trim(),
            verified = (expected.albumArtist?.trim() ?: "") == (actual.albumArtist?.trim() ?: "")
        ),
        FieldWriteVerification(
            field = "Track #",
            expected = expected.trackNumber?.toString(),
            actual = actual.trackNumber?.toString(),
            verified = expected.trackNumber == actual.trackNumber
        ),
        FieldWriteVerification(
            field = "Year",
            expected = expected.year?.toString(),
            actual = actual.year?.toString(),
            verified = expected.year == actual.year
        ),
        FieldWriteVerification(
            field = "Disc #",
            expected = expected.discNumber?.toString(),
            actual = actual.discNumber?.toString(),
            verified = expected.discNumber == actual.discNumber
        )
    )

    // -------------------------------------------------------------------------
    // MP3 (ID3v2) reader/writer
    // -------------------------------------------------------------------------

    private data class Id3Frame(
        val id: String,
        val flags: Short,
        val payload: ByteArray
    )

    private fun rewriteMp3Stream(
        input: InputStream,
        output: OutputStream,
        fields: EditableMetadataFields
    ): TransformStats {
        val header = ByteArray(10)
        val headerRead = readUpTo(input, header, 10)
        val preservedFrames = mutableListOf<Id3Frame>()
        val targetVersion: Int
        val leftoverPrefix: ByteArray

        if (headerRead == 10 &&
            header[0] == 'I'.code.toByte() &&
            header[1] == 'D'.code.toByte() &&
            header[2] == '3'.code.toByte()
        ) {
            val major = header[3].toInt() and 0xFF
            val flags = header[5].toInt() and 0xFF
            val tagSize = decodeSynchsafe(header, 6)
            val tagBody = readExactBytes(input, tagSize)
            leftoverPrefix = ByteArray(0)

            val parsedVersion = if (major == 4) 4 else 3
            targetVersion = parsedVersion
            if (major in 3..4 && (flags and 0x80) == 0) {
                var offset = 0
                if ((flags and 0x40) != 0 && tagBody.size >= 4) {
                    val extLen = if (major == 4) decodeSynchsafe(tagBody, 0) else readIntBE(tagBody, 0) + 4
                    offset = extLen.coerceIn(0, tagBody.size)
                }
                while (offset + 10 <= tagBody.size) {
                    if (tagBody[offset] == 0.toByte()) break
                    val frameId = String(tagBody, offset, 4, StandardCharsets.US_ASCII)
                    val frameSize = if (major == 4) {
                        decodeSynchsafe(tagBody, offset + 4)
                    } else {
                        readIntBE(tagBody, offset + 4)
                    }
                    val frameFlags = (((tagBody[offset + 8].toInt() and 0xFF) shl 8) or
                        (tagBody[offset + 9].toInt() and 0xFF)).toShort()
                    offset += 10
                    if (frameSize < 0 || offset + frameSize > tagBody.size) break
                    val frameBytes = tagBody.copyOfRange(offset, offset + frameSize)
                    offset += frameSize
                    if (frameId !in MANAGED_ID3_FRAMES) {
                        preservedFrames += Id3Frame(frameId, frameFlags, frameBytes)
                    }
                }
            }
        } else {
            targetVersion = 3
            leftoverPrefix = header.copyOf(headerRead)
        }

        val updatedFrames = buildList {
            add(buildId3TextFrame("TIT2", fields.title.trim(), targetVersion))
            fields.artist?.trim()?.takeIf { it.isNotEmpty() }?.let {
                add(buildId3TextFrame("TPE1", it, targetVersion))
            }
            fields.album?.trim()?.takeIf { it.isNotEmpty() }?.let {
                add(buildId3TextFrame("TALB", it, targetVersion))
            }
            fields.albumArtist?.trim()?.takeIf { it.isNotEmpty() }?.let {
                add(buildId3TextFrame("TPE2", it, targetVersion))
            }
            fields.trackNumber?.takeIf { it > 0 }?.let {
                add(buildId3TextFrame("TRCK", it.toString(), targetVersion))
            }
            fields.discNumber?.takeIf { it > 0 }?.let {
                add(buildId3TextFrame("TPOS", it.toString(), targetVersion))
            }
            fields.year?.takeIf { it > 0 }?.let {
                val yearFrameId = if (targetVersion == 4) "TDRC" else "TYER"
                add(buildId3TextFrame(yearFrameId, it.toString(), targetVersion))
            }
            addAll(preservedFrames)
        }

        val framesStream = ByteArrayOutputStream()
        for (frame in updatedFrames) {
            framesStream.write(frame.id.toByteArray(StandardCharsets.US_ASCII))
            val sizeBytes = ByteArray(4)
            if (targetVersion == 4) {
                encodeSynchsafe(frame.payload.size, sizeBytes, 0)
            } else {
                writeIntBE(frame.payload.size, sizeBytes, 0)
            }
            framesStream.write(sizeBytes)
            framesStream.write((frame.flags.toInt() ushr 8) and 0xFF)
            framesStream.write(frame.flags.toInt() and 0xFF)
            framesStream.write(frame.payload)
        }
        val bodyBytes = framesStream.toByteArray()

        val id3Header = ByteArray(10)
        id3Header[0] = 'I'.code.toByte()
        id3Header[1] = 'D'.code.toByte()
        id3Header[2] = '3'.code.toByte()
        id3Header[3] = targetVersion.toByte()
        id3Header[4] = 0
        id3Header[5] = 0
        encodeSynchsafe(bodyBytes.size, id3Header, 6)

        output.write(id3Header)
        output.write(bodyBytes)

        val crc = CRC32()
        var payloadCount = 0L
        if (leftoverPrefix.isNotEmpty()) {
            output.write(leftoverPrefix)
            crc.update(leftoverPrefix)
            payloadCount += leftoverPrefix.size
        }
        val buf = ByteArray(BUFFER_SIZE)
        while (true) {
            val read = input.read(buf)
            if (read <= 0) break
            output.write(buf, 0, read)
            crc.update(buf, 0, read)
            payloadCount += read
        }
        output.flush()
        return TransformStats(payloadBytes = payloadCount, payloadCrc32 = crc.value)
    }

    private fun buildId3TextFrame(frameId: String, text: String, version: Int): Id3Frame {
        val payload = if (version == 4) {
            val utf8 = text.toByteArray(StandardCharsets.UTF_8)
            ByteArray(1 + utf8.size).apply {
                this[0] = 0x03
                System.arraycopy(utf8, 0, this, 1, utf8.size)
            }
        } else {
            val utf16 = text.toByteArray(Charset.forName("UTF-16LE"))
            ByteArray(3 + utf16.size).apply {
                this[0] = 0x01
                this[1] = 0xFF.toByte()
                this[2] = 0xFE.toByte()
                System.arraycopy(utf16, 0, this, 3, utf16.size)
            }
        }
        return Id3Frame(id = frameId, flags = 0, payload = payload)
    }

    private fun readMp3Tags(input: InputStream): ParsedTagSnapshot {
        val header = ByteArray(10)
        val headerRead = readUpTo(input, header, 10)
        var title = ""
        var artist: String? = null
        var album: String? = null
        var albumArtist: String? = null
        var trackNumber: Int? = null
        var year: Int? = null
        var discNumber: Int? = null

        val crc = CRC32()
        var payloadCount = 0L

        if (headerRead == 10 &&
            header[0] == 'I'.code.toByte() &&
            header[1] == 'D'.code.toByte() &&
            header[2] == '3'.code.toByte()
        ) {
            val major = header[3].toInt() and 0xFF
            val flags = header[5].toInt() and 0xFF
            val tagSize = decodeSynchsafe(header, 6)
            val tagBody = readExactBytes(input, tagSize)
            var offset = 0
            if ((flags and 0x40) != 0 && tagBody.size >= 4) {
                val extLen = if (major == 4) decodeSynchsafe(tagBody, 0) else readIntBE(tagBody, 0) + 4
                offset = extLen.coerceIn(0, tagBody.size)
            }
            while (offset + 10 <= tagBody.size) {
                if (tagBody[offset] == 0.toByte()) break
                val frameId = String(tagBody, offset, 4, StandardCharsets.US_ASCII)
                val frameSize = if (major == 4) decodeSynchsafe(tagBody, offset + 4) else readIntBE(tagBody, offset + 4)
                offset += 10
                if (frameSize < 0 || offset + frameSize > tagBody.size) break
                val frameBytes = tagBody.copyOfRange(offset, offset + frameSize)
                offset += frameSize
                when (frameId) {
                    "TIT2" -> title = decodeId3TextFrame(frameBytes).orEmpty()
                    "TPE1" -> artist = decodeId3TextFrame(frameBytes)
                    "TALB" -> album = decodeId3TextFrame(frameBytes)
                    "TPE2" -> albumArtist = decodeId3TextFrame(frameBytes)
                    "TRCK" -> trackNumber = AudioFormatSupport.parseTrackNumber(decodeId3TextFrame(frameBytes))
                    "TPOS" -> discNumber = AudioFormatSupport.parseTrackNumber(decodeId3TextFrame(frameBytes))
                    "TYER", "TDRC" -> if (year == null) {
                        year = decodeId3TextFrame(frameBytes)?.take(4)?.toIntOrNull()
                    }
                }
            }
        } else if (headerRead > 0) {
            crc.update(header, 0, headerRead)
            payloadCount += headerRead
        }

        val buf = ByteArray(BUFFER_SIZE)
        while (true) {
            val read = input.read(buf)
            if (read <= 0) break
            crc.update(buf, 0, read)
            payloadCount += read
        }

        return ParsedTagSnapshot(
            tags = EditableMetadataFields(
                title = title,
                artist = artist,
                album = album,
                albumArtist = albumArtist,
                trackNumber = trackNumber,
                year = year,
                discNumber = discNumber
            ),
            payloadBytes = payloadCount,
            payloadCrc32 = crc.value
        )
    }

    private fun decodeId3TextFrame(bytes: ByteArray): String? {
        if (bytes.isEmpty()) return null
        val encoding = bytes[0].toInt() and 0xFF
        val content = bytes.copyOfRange(1, bytes.size)
        val decoded = when (encoding) {
            0 -> String(content, StandardCharsets.ISO_8859_1)
            1 -> String(content, Charset.forName("UTF-16"))
            2 -> String(content, Charset.forName("UTF-16BE"))
            3 -> String(content, StandardCharsets.UTF_8)
            else -> String(content, StandardCharsets.UTF_8)
        }
        return decoded.trim('\u0000', ' ', '\t', '\r', '\n').ifEmpty { null }
    }

    // -------------------------------------------------------------------------
    // FLAC (VORBIS_COMMENT) reader/writer
    // -------------------------------------------------------------------------

    private data class FlacBlock(
        val type: Int,
        val payload: ByteArray
    )

    private fun rewriteFlacStream(
        input: InputStream,
        output: OutputStream,
        fields: EditableMetadataFields
    ): TransformStats {
        val magic = readExactBytes(input, 4)
        if (String(magic, StandardCharsets.US_ASCII) != "fLaC") {
            throw IllegalArgumentException("Invalid FLAC header.")
        }

        val blocks = mutableListOf<FlacBlock>()
        var vendor = "CHOOM"
        val preservedComments = mutableListOf<String>()
        var foundVorbisComment = false

        while (true) {
            val blockHeader = readExactBytes(input, 4)
            val isLast = (blockHeader[0].toInt() and 0x80) != 0
            val blockType = blockHeader[0].toInt() and 0x7F
            val length = ((blockHeader[1].toInt() and 0xFF) shl 16) or
                ((blockHeader[2].toInt() and 0xFF) shl 8) or
                (blockHeader[3].toInt() and 0xFF)
            val payload = readExactBytes(input, length)
            if (blockType == 4) {
                foundVorbisComment = true
                val parsed = parseVorbisCommentPayload(payload)
                vendor = parsed.vendor
                preservedComments += parsed.comments.filterNot { comment ->
                    val key = comment.substringBefore('=').uppercase(Locale.ROOT)
                    key in MANAGED_VORBIS_KEYS
                }
            } else {
                blocks += FlacBlock(blockType, payload)
            }
            if (isLast) break
        }

        val updatedComments = buildList {
            add("TITLE=${fields.title.trim()}")
            fields.artist?.trim()?.takeIf { it.isNotEmpty() }?.let { add("ARTIST=$it") }
            fields.album?.trim()?.takeIf { it.isNotEmpty() }?.let { add("ALBUM=$it") }
            fields.albumArtist?.trim()?.takeIf { it.isNotEmpty() }?.let { add("ALBUMARTIST=$it") }
            fields.trackNumber?.takeIf { it > 0 }?.let { add("TRACKNUMBER=$it") }
            fields.discNumber?.takeIf { it > 0 }?.let { add("DISCNUMBER=$it") }
            fields.year?.takeIf { it > 0 }?.let { add("DATE=$it") }
            addAll(preservedComments)
        }
        val vorbisPayload = encodeVorbisCommentPayload(vendor, updatedComments)

        // Insert updated VORBIS_COMMENT right after STREAMINFO (index 1) or append if missing
        val finalBlocks = if (foundVorbisComment || blocks.isNotEmpty()) {
            val insertIdx = if (blocks.isNotEmpty() && blocks[0].type == 0) 1 else 0
            blocks.toMutableList().apply {
                add(insertIdx, FlacBlock(type = 4, payload = vorbisPayload))
            }
        } else {
            listOf(FlacBlock(type = 4, payload = vorbisPayload))
        }

        output.write(magic)
        finalBlocks.forEachIndexed { index, block ->
            val isLast = index == finalBlocks.lastIndex
            val len = block.payload.size
            val hdr = ByteArray(4)
            hdr[0] = ((if (isLast) 0x80 else 0x00) or (block.type and 0x7F)).toByte()
            hdr[1] = ((len ushr 16) and 0xFF).toByte()
            hdr[2] = ((len ushr 8) and 0xFF).toByte()
            hdr[3] = (len and 0xFF).toByte()
            output.write(hdr)
            output.write(block.payload)
        }

        val crc = CRC32()
        var payloadCount = 0L
        val buf = ByteArray(BUFFER_SIZE)
        while (true) {
            val read = input.read(buf)
            if (read <= 0) break
            output.write(buf, 0, read)
            crc.update(buf, 0, read)
            payloadCount += read
        }
        output.flush()
        return TransformStats(payloadBytes = payloadCount, payloadCrc32 = crc.value)
    }

    private fun readFlacTags(input: InputStream): ParsedTagSnapshot {
        val magic = readExactBytes(input, 4)
        if (String(magic, StandardCharsets.US_ASCII) != "fLaC") {
            throw IllegalArgumentException("Invalid FLAC header.")
        }

        var title = ""
        var artist: String? = null
        var album: String? = null
        var albumArtist: String? = null
        var trackNumber: Int? = null
        var year: Int? = null
        var discNumber: Int? = null

        while (true) {
            val blockHeader = readExactBytes(input, 4)
            val isLast = (blockHeader[0].toInt() and 0x80) != 0
            val blockType = blockHeader[0].toInt() and 0x7F
            val length = ((blockHeader[1].toInt() and 0xFF) shl 16) or
                ((blockHeader[2].toInt() and 0xFF) shl 8) or
                (blockHeader[3].toInt() and 0xFF)
            val payload = readExactBytes(input, length)
            if (blockType == 4) {
                val parsed = parseVorbisCommentPayload(payload)
                for (entry in parsed.comments) {
                    val eqIdx = entry.indexOf('=')
                    if (eqIdx <= 0) continue
                    val key = entry.substring(0, eqIdx).uppercase(Locale.ROOT)
                    val value = entry.substring(eqIdx + 1).trim()
                    when (key) {
                        "TITLE" -> title = value
                        "ARTIST" -> artist = value.ifEmpty { null }
                        "ALBUM" -> album = value.ifEmpty { null }
                        "ALBUMARTIST", "ALBUM ARTIST" -> albumArtist = value.ifEmpty { null }
                        "TRACKNUMBER" -> trackNumber = AudioFormatSupport.parseTrackNumber(value)
                        "DISCNUMBER" -> discNumber = AudioFormatSupport.parseTrackNumber(value)
                        "DATE", "YEAR" -> if (year == null) year = value.take(4).toIntOrNull()
                    }
                }
            }
            if (isLast) break
        }

        val crc = CRC32()
        var payloadCount = 0L
        val buf = ByteArray(BUFFER_SIZE)
        while (true) {
            val read = input.read(buf)
            if (read <= 0) break
            crc.update(buf, 0, read)
            payloadCount += read
        }

        return ParsedTagSnapshot(
            tags = EditableMetadataFields(
                title = title,
                artist = artist,
                album = album,
                albumArtist = albumArtist,
                trackNumber = trackNumber,
                year = year,
                discNumber = discNumber
            ),
            payloadBytes = payloadCount,
            payloadCrc32 = crc.value
        )
    }

    private data class ParsedVorbisComments(
        val vendor: String,
        val comments: List<String>
    )

    private fun parseVorbisCommentPayload(payload: ByteArray): ParsedVorbisComments {
        val buf = ByteBuffer.wrap(payload).order(ByteOrder.LITTLE_ENDIAN)
        if (buf.remaining() < 8) return ParsedVorbisComments("CHOOM", emptyList())
        val vendorLen = buf.int.coerceIn(0, buf.remaining())
        val vendorBytes = ByteArray(vendorLen)
        buf.get(vendorBytes)
        val vendor = String(vendorBytes, StandardCharsets.UTF_8)
        if (buf.remaining() < 4) return ParsedVorbisComments(vendor, emptyList())
        val count = buf.int.coerceAtLeast(0)
        val comments = ArrayList<String>(count.coerceAtMost(256))
        repeat(count) {
            if (buf.remaining() < 4) return ParsedVorbisComments(vendor, comments)
            val len = buf.int
            if (len < 0 || len > buf.remaining()) return ParsedVorbisComments(vendor, comments)
            val entryBytes = ByteArray(len)
            buf.get(entryBytes)
            comments += String(entryBytes, StandardCharsets.UTF_8)
        }
        return ParsedVorbisComments(vendor, comments)
    }

    private fun encodeVorbisCommentPayload(vendor: String, comments: List<String>): ByteArray {
        val out = ByteArrayOutputStream()
        val vendorBytes = vendor.toByteArray(StandardCharsets.UTF_8)
        out.write(intLE(vendorBytes.size))
        out.write(vendorBytes)
        out.write(intLE(comments.size))
        for (comment in comments) {
            val entryBytes = comment.toByteArray(StandardCharsets.UTF_8)
            out.write(intLE(entryBytes.size))
            out.write(entryBytes)
        }
        return out.toByteArray()
    }

    // -------------------------------------------------------------------------
    // Binary Helpers
    // -------------------------------------------------------------------------

    private fun readUpTo(input: InputStream, dest: ByteArray, count: Int): Int {
        var offset = 0
        while (offset < count) {
            val r = input.read(dest, offset, count - offset)
            if (r <= 0) break
            offset += r
        }
        return offset
    }

    private fun readExactBytes(input: InputStream, count: Int): ByteArray {
        if (count <= 0) return ByteArray(0)
        val out = ByteArray(count)
        var offset = 0
        while (offset < count) {
            val r = input.read(out, offset, count - offset)
            if (r <= 0) throw EOFException("Unexpected end of stream")
            offset += r
        }
        return out
    }

    private fun decodeSynchsafe(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0x7F) shl 21) or
            ((bytes[offset + 1].toInt() and 0x7F) shl 14) or
            ((bytes[offset + 2].toInt() and 0x7F) shl 7) or
            (bytes[offset + 3].toInt() and 0x7F)

    private fun encodeSynchsafe(value: Int, dest: ByteArray, offset: Int) {
        dest[offset] = ((value ushr 21) and 0x7F).toByte()
        dest[offset + 1] = ((value ushr 14) and 0x7F).toByte()
        dest[offset + 2] = ((value ushr 7) and 0x7F).toByte()
        dest[offset + 3] = (value and 0x7F).toByte()
    }

    private fun readIntBE(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0xFF) shl 24) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
            (bytes[offset + 3].toInt() and 0xFF)

    private fun writeIntBE(value: Int, dest: ByteArray, offset: Int) {
        dest[offset] = ((value ushr 24) and 0xFF).toByte()
        dest[offset + 1] = ((value ushr 16) and 0xFF).toByte()
        dest[offset + 2] = ((value ushr 8) and 0xFF).toByte()
        dest[offset + 3] = (value and 0xFF).toByte()
    }

    private fun intLE(value: Int): ByteArray = ByteArray(4).apply {
        this[0] = (value and 0xFF).toByte()
        this[1] = ((value ushr 8) and 0xFF).toByte()
        this[2] = ((value ushr 16) and 0xFF).toByte()
        this[3] = ((value ushr 24) and 0xFF).toByte()
    }

    companion object {
        private const val BUFFER_SIZE = 16 * 1024
        private val WRITABLE_STANDARD_FIELDS = setOf(
            "Title", "Artist", "Album", "Album artist", "Track #", "Disc #", "Year"
        )
        private val MANAGED_ID3_FRAMES = setOf("TIT2", "TPE1", "TALB", "TPE2", "TRCK", "TPOS", "TYER", "TDRC")
        private val MANAGED_VORBIS_KEYS = setOf(
            "TITLE", "ARTIST", "ALBUM", "ALBUMARTIST", "ALBUM ARTIST", "TRACKNUMBER", "DISCNUMBER", "DATE", "YEAR"
        )
    }
}

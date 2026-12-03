package com.choom.app.metadata

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EmbeddedMetadataWriterTest {

    private lateinit var context: Context
    private lateinit var writer: EmbeddedMetadataWriter

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        writer = EmbeddedMetadataWriter(context, UnconfinedTestDispatcher())
    }

    @Test
    fun `capability reports writable containers and read-only fallback explanation`() {
        val mp3 = writer.capabilityFor("audio/mpeg", "track.mp3")
        assertTrue(mp3.embeddedWriteSupported)
        assertEquals("MP3", mp3.codec)

        val flac = writer.capabilityFor("audio/flac", "track.flac")
        assertTrue(flac.embeddedWriteSupported)
        assertEquals("FLAC", flac.codec)

        val wav = writer.capabilityFor("audio/wav", "track.wav")
        assertFalse(wav.embeddedWriteSupported)
        assertTrue(wav.note.contains("read-only"))
    }

    @Test
    fun `mp3 rewrite adds verified ID3 tags and preserves audio payload verbatim`() {
        val fakeMpegAudio = ByteArray(1024) { idx -> (idx * 31 and 0xFF).toByte() }
        val fields = EditableMetadataFields(
            title = "Neon Skyline",
            artist = "Analog Youth",
            album = "After Hours",
            albumArtist = "Analog Youth",
            trackNumber = 3,
            year = 2026
        )

        val rewritten = ByteArrayOutputStream()
        val stats = writer.rewriteStream(
            input = ByteArrayInputStream(fakeMpegAudio),
            output = rewritten,
            codec = "MP3",
            fields = fields
        )

        val outBytes = rewritten.toByteArray()
        assertEquals('I'.code.toByte(), outBytes[0])
        assertEquals('D'.code.toByte(), outBytes[1])
        assertEquals('3'.code.toByte(), outBytes[2])

        val readBack = writer.readTagsFromStream(ByteArrayInputStream(outBytes), "MP3")
        assertEquals(stats.payloadBytes, readBack.payloadBytes)
        assertEquals(stats.payloadCrc32, readBack.payloadCrc32)
        val checks = writer.verifyFields(fields, readBack.tags)
        assertTrue(checks.all { it.verified })
    }

    @Test
    fun `mp3 transactional file write succeeds with read-back verification`() = runTest {
        val fakeMpegAudio = ByteArray(512) { 0x5A }
        val tempFile = File(context.cacheDir, "test_track_${System.nanoTime()}.mp3")
        try {
            tempFile.writeBytes(fakeMpegAudio)
            val fields = EditableMetadataFields(
                title = "Night Bus",
                artist = "Mira Solis",
                album = "Transit",
                albumArtist = "Mira Solis",
                trackNumber = 7,
                year = 2025,
                discNumber = 2
            )

            val outcome = writer.writeEmbeddedTags(
                trackId = "trk-mp3-1",
                uriString = Uri.fromFile(tempFile).toString(),
                mimeType = "audio/mpeg",
                filePathHint = tempFile.absolutePath,
                fields = fields
            )

            assertTrue(outcome is MetadataWriteOutcome.Verified)
            val verified = outcome as MetadataWriteOutcome.Verified
            assertTrue(verified.audioPayloadPreserved)
            assertTrue(verified.fieldResults.all { it.verified })

            val reloaded = tempFile.inputStream().use { writer.readTagsFromStream(it, "MP3") }
            assertEquals("Night Bus", reloaded.tags.title)
            assertEquals("Mira Solis", reloaded.tags.artist)
            assertEquals(2, reloaded.tags.discNumber)
            assertEquals(512L, reloaded.payloadBytes)
        } finally {
            tempFile.delete()
        }
    }

    @Test
    fun `flac rewrite updates vorbis comments while keeping extra comments and audio frames`() {
        val flacInput = buildMinimalFlac(
            comments = listOf("TITLE=Old Title", "ARTIST=Old Artist", "LYRICS=Keep me intact"),
            audioPayload = ByteArray(640) { (it and 0x7F).toByte() }
        )
        val fields = EditableMetadataFields(
            title = "Copper Patch",
            artist = "Hana Kuroda",
            album = "Modular Studies",
            albumArtist = "Hana Kuroda",
            trackNumber = 2,
            year = 2026,
            discNumber = 3
        )

        val rewritten = ByteArrayOutputStream()
        val stats = writer.rewriteStream(
            input = ByteArrayInputStream(flacInput),
            output = rewritten,
            codec = "FLAC",
            fields = fields
        )

        val outBytes = rewritten.toByteArray()
        assertTrue(String(outBytes, StandardCharsets.UTF_8).contains("LYRICS=Keep me intact"))

        val readBack = writer.readTagsFromStream(ByteArrayInputStream(outBytes), "FLAC")
        assertEquals(640L, readBack.payloadBytes)
        assertEquals(stats.payloadCrc32, readBack.payloadCrc32)
        val checks = writer.verifyFields(fields, readBack.tags)
        assertTrue(checks.all { it.verified })
    }

    private fun buildMinimalFlac(comments: List<String>, audioPayload: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write("fLaC".toByteArray(StandardCharsets.US_ASCII))

        // STREAMINFO (block type 0, not last, 34 bytes)
        val streamInfo = ByteArray(34)
        out.write(byteArrayOf(0x00, 0x00, 0x00, 34))
        out.write(streamInfo)

        // VORBIS_COMMENT (block type 4, last = 1 -> 0x84)
        val vc = ByteArrayOutputStream()
        val vendor = "CHOOM".toByteArray(StandardCharsets.UTF_8)
        vc.write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(vendor.size).array())
        vc.write(vendor)
        vc.write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(comments.size).array())
        for (c in comments) {
            val cb = c.toByteArray(StandardCharsets.UTF_8)
            vc.write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(cb.size).array())
            vc.write(cb)
        }
        val vcBytes = vc.toByteArray()
        out.write(
            byteArrayOf(
                0x84.toByte(),
                ((vcBytes.size ushr 16) and 0xFF).toByte(),
                ((vcBytes.size ushr 8) and 0xFF).toByte(),
                (vcBytes.size and 0xFF).toByte()
            )
        )
        out.write(vcBytes)
        out.write(audioPayload)
        return out.toByteArray()
    }
}

package com.choom.app.lyrics

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.choom.app.core.database.entity.LyricsSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EmbeddedLyricsExtractorTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val extractor = EmbeddedLyricsExtractor(context)

    @Test
    fun `extracts ID3v2_3 USLT UTF-8 embedded lyrics`() {
        val lyrics = "[00:04.00]Line one from ID3\n[00:08.50]Line two from ID3"
        val payload = ByteArrayOutputStream().apply {
            write(3) // UTF-8
            write("eng".toByteArray(StandardCharsets.US_ASCII))
            write(0) // empty descriptor null terminator
            write(lyrics.toByteArray(StandardCharsets.UTF_8))
        }.toByteArray()

        val id3Bytes = buildId3v23("USLT", payload)
        val extracted = extractor.extractFromStream(ByteArrayInputStream(id3Bytes), "MP3")

        assertNotNull(extracted)
        assertEquals(LyricsSource.EMBEDDED, extracted!!.source)
        val parsed = LrcParser.parse(extracted.rawText, extracted.source)
        assertTrue(parsed is ParsedLyrics.Timed)
        assertEquals(2, (parsed as ParsedLyrics.Timed).lines.size)
        assertEquals("Line one from ID3", parsed.lines[0].text)
    }

    @Test
    fun `extracts ID3v2_4 SYLT synchronized millisecond lyrics`() {
        val payload = ByteArrayOutputStream().apply {
            write(3) // UTF-8
            write("eng".toByteArray(StandardCharsets.US_ASCII))
            write(2) // timestamp format = milliseconds
            write(1) // content type = lyrics
            write(0) // empty descriptor
            write("First sync line".toByteArray(StandardCharsets.UTF_8))
            write(0)
            write(intBE(12_500))
            write("Second sync line".toByteArray(StandardCharsets.UTF_8))
            write(0)
            write(intBE(65_000))
        }.toByteArray()

        val id3Bytes = buildId3v24("SYLT", payload)
        val extracted = extractor.extractFromStream(ByteArrayInputStream(id3Bytes), "MP3")

        assertNotNull(extracted)
        val parsed = LrcParser.parse(extracted!!.rawText, extracted.source) as ParsedLyrics.Timed
        assertEquals(2, parsed.lines.size)
        assertEquals(12_500L, parsed.lines[0].timestampMs)
        assertEquals("First sync line", parsed.lines[0].text)
        assertEquals(65_000L, parsed.lines[1].timestampMs)
        assertEquals("Second sync line", parsed.lines[1].text)
    }

    @Test
    fun `extracts FLAC Vorbis comment LYRICS block`() {
        val vendor = "reference libFLAC"
        val comment = "LYRICS=Verse one in FLAC\nVerse two in FLAC"
        val vorbisPayload = ByteArrayOutputStream().apply {
            val vendorBytes = vendor.toByteArray(StandardCharsets.UTF_8)
            write(intLE(vendorBytes.size))
            write(vendorBytes)
            write(intLE(1))
            val commentBytes = comment.toByteArray(StandardCharsets.UTF_8)
            write(intLE(commentBytes.size))
            write(commentBytes)
        }.toByteArray()

        val flacStream = ByteArrayOutputStream().apply {
            write("fLaC".toByteArray(StandardCharsets.US_ASCII))
            // Block 0: STREAMINFO (type 0, not last, 4 bytes dummy)
            write(0x00)
            write(0x00); write(0x00); write(0x04)
            write(byteArrayOf(1, 2, 3, 4))
            // Block 1: VORBIS_COMMENT (type 4, isLast = true -> 0x84)
            write(0x84)
            write((vorbisPayload.size shr 16) and 0xFF)
            write((vorbisPayload.size shr 8) and 0xFF)
            write(vorbisPayload.size and 0xFF)
            write(vorbisPayload)
        }.toByteArray()

        val extracted = extractor.extractFromStream(ByteArrayInputStream(flacStream), "FLAC")
        assertNotNull(extracted)
        assertEquals("Verse one in FLAC\nVerse two in FLAC", extracted!!.rawText)
    }

    @Test
    fun `extracts MP4 M4A clyr atom after mdat`() {
        val lyricsBytes = "M4A embedded chorus".toByteArray(StandardCharsets.UTF_8)
        val dataBox = buildMp4Box("data", ByteArrayOutputStream().apply {
            write(intBE(1)) // UTF-8 type indicator
            write(intBE(0)) // locale
            write(lyricsBytes)
        }.toByteArray())
        val clyrBox = buildMp4RawBox(
            byteArrayOf(0xA9.toByte(), 'l'.code.toByte(), 'y'.code.toByte(), 'r'.code.toByte()),
            dataBox
        )
        val ilstBox = buildMp4Box("ilst", clyrBox)
        val metaBox = buildMp4Box("meta", ByteArray(4) + ilstBox)
        val udtaBox = buildMp4Box("udta", metaBox)
        val moovBox = buildMp4Box("moov", udtaBox)
        val ftypBox = buildMp4Box("ftyp", "M4A ".toByteArray(StandardCharsets.US_ASCII))
        val mdatBox = buildMp4Box("mdat", ByteArray(64))

        val mp4Stream = ftypBox + mdatBox + moovBox
        val extracted = extractor.extractFromStream(ByteArrayInputStream(mp4Stream), "M4A")
        assertNotNull(extracted)
        assertEquals("M4A embedded chorus", extracted!!.rawText)
    }

    private fun buildId3v23(frameId: String, payload: ByteArray): ByteArray {
        val frame = ByteArrayOutputStream().apply {
            write(frameId.toByteArray(StandardCharsets.ISO_8859_1))
            write(intBE(payload.size))
            write(0); write(0) // flags
            write(payload)
        }.toByteArray()
        return ByteArrayOutputStream().apply {
            write("ID3".toByteArray(StandardCharsets.US_ASCII))
            write(3); write(0); write(0)
            write(synchsafe(frame.size))
            write(frame)
        }.toByteArray()
    }

    private fun buildId3v24(frameId: String, payload: ByteArray): ByteArray {
        val frame = ByteArrayOutputStream().apply {
            write(frameId.toByteArray(StandardCharsets.ISO_8859_1))
            write(synchsafe(payload.size))
            write(0); write(0) // flags
            write(payload)
        }.toByteArray()
        return ByteArrayOutputStream().apply {
            write("ID3".toByteArray(StandardCharsets.US_ASCII))
            write(4); write(0); write(0)
            write(synchsafe(frame.size))
            write(frame)
        }.toByteArray()
    }

    private fun buildMp4Box(type: String, payload: ByteArray): ByteArray =
        buildMp4RawBox(type.toByteArray(StandardCharsets.ISO_8859_1), payload)

    private fun buildMp4RawBox(typeBytes: ByteArray, payload: ByteArray): ByteArray =
        ByteArrayOutputStream().apply {
            write(intBE(8 + payload.size))
            write(typeBytes)
            write(payload)
        }.toByteArray()

    private fun synchsafe(value: Int): ByteArray = byteArrayOf(
        ((value shr 21) and 0x7F).toByte(),
        ((value shr 14) and 0x7F).toByte(),
        ((value shr 7) and 0x7F).toByte(),
        (value and 0x7F).toByte()
    )

    private fun intBE(value: Int): ByteArray = byteArrayOf(
        ((value shr 24) and 0xFF).toByte(),
        ((value shr 16) and 0xFF).toByte(),
        ((value shr 8) and 0xFF).toByte(),
        (value and 0xFF).toByte()
    )

    private fun intLE(value: Int): ByteArray = byteArrayOf(
        (value and 0xFF).toByte(),
        ((value shr 8) and 0xFF).toByte(),
        ((value shr 16) and 0xFF).toByte(),
        ((value shr 24) and 0xFF).toByte()
    )
}

package com.choom.app.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioFormatSupportTest {

    @Test
    fun `filters supported audio formats and rejects non-audio files`() {
        assertTrue(AudioFormatSupport.isSupportedAudio("audio/flac", "01.flac"))
        assertTrue(AudioFormatSupport.isSupportedAudio("audio/mpeg", "02.mp3"))
        assertTrue(AudioFormatSupport.isSupportedAudio("audio/mp4", "03.m4a"))
        assertTrue(AudioFormatSupport.isSupportedAudio("audio/opus", "04.opus"))
        assertTrue(AudioFormatSupport.isSupportedAudio(null, "05.wav"))

        assertFalse(AudioFormatSupport.isSupportedAudio("image/jpeg", "cover.jpg"))
        assertFalse(AudioFormatSupport.isSupportedAudio("text/plain", "01.lrc"))
        assertFalse(AudioFormatSupport.isSupportedAudio("video/mp4", "clip.mp4"))
    }

    @Test
    fun `derives codec labels and normalizes metadata cleanly`() {
        assertEquals("FLAC", AudioFormatSupport.deriveCodecLabel("audio/x-flac", "track.flac"))
        assertEquals("OPUS", AudioFormatSupport.deriveCodecLabel("audio/opus", "track.opus"))
        assertEquals("MP3", AudioFormatSupport.deriveCodecLabel("audio/mpeg", "track.mp3"))
        assertEquals("M4A", AudioFormatSupport.deriveCodecLabel("audio/mp4", "track.m4a"))
        assertEquals("WAV", AudioFormatSupport.deriveCodecLabel(null, "track.wav"))

        assertEquals("01 Midnight Signal", AudioFormatSupport.resolveDisplayTitle("<unknown>", "01 Midnight Signal.flac"))
        assertEquals("Midnight Signal", AudioFormatSupport.resolveDisplayTitle("  Midnight Signal  ", "01.flac"))
        assertEquals(3, AudioFormatSupport.parseTrackNumber("03/12"))
        assertNull(AudioFormatSupport.parseTrackNumber("0"))
        assertEquals("03:42", AudioFormatSupport.formatDuration(222_000L))
        assertEquals("1:01:05", AudioFormatSupport.formatDuration(3_665_000L))
    }
}

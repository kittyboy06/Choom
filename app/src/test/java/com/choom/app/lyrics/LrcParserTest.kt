package com.choom.app.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LrcParserTest {

    @Test
    fun `parses multi-timestamp lines, offset tag, BOM, and skips malformed lines`() {
        val raw = """
            ${"\uFEFF"}[ti:Midnight Signal]
            [offset:500]
            [00:10.00][01:05.50]Repeated chorus line
            [00:25.250]Middle verse
            [99:99.00]Invalid seconds line
        """.trimIndent()

        val result = LrcParser.parse(raw)
        assertTrue(result is ParsedLyrics.Timed)
        val timed = result as ParsedLyrics.Timed

        assertEquals(3, timed.lines.size)
        assertEquals(1, timed.malformedLineCount)
        assertEquals(10_500L, timed.lines[0].timestampMs)
        assertEquals("Repeated chorus line", timed.lines[0].text)
        assertEquals(25_750L, timed.lines[1].timestampMs)
        assertEquals(66_000L, timed.lines[2].timestampMs)
    }

    @Test
    fun `falls back to plain lyrics when no valid timestamps exist`() {
        val raw = """
            First unsynchronized line
            Second unsynchronized line
        """.trimIndent()

        val result = LrcParser.parse(raw)
        assertTrue(result is ParsedLyrics.Plain)
        val plain = result as ParsedLyrics.Plain
        assertEquals(listOf("First unsynchronized line", "Second unsynchronized line"), plain.lines)
    }

    @Test
    fun `blank input returns empty lyrics`() {
        assertEquals(ParsedLyrics.Empty, LrcParser.parse("   \n  "))
        assertEquals(ParsedLyrics.Empty, LrcParser.parse(null))
    }
}

package com.choom.app.ui.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ArtistParserTest {

    @Test
    fun `splitArtists splits comma separated collaborators and trims whitespace`() {
        assertEquals(
            listOf("Artist A", "Artist B", "Artist C"),
            ArtistParser.splitArtists(" Artist A , Artist B,Artist C ")
        )
    }

    @Test
    fun `splitArtists deduplicates case-insensitively and falls back on blank`() {
        assertEquals(
            listOf("Analog Youth", "Kestrel"),
            ArtistParser.splitArtists("Analog Youth, analog youth, Kestrel, ")
        )
        assertEquals(
            listOf("Unknown artist"),
            ArtistParser.splitArtists("  ,  ")
        )
        assertEquals(
            listOf("Unknown artist"),
            ArtistParser.splitArtists(null)
        )
    }
}

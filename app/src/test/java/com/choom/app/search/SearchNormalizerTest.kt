package com.choom.app.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchNormalizerTest {

    @Test
    fun `normalization ignores case, extra whitespace, and diacritics`() {
        assertEquals("cafe signal", SearchNormalizer.normalizeText("  Café   Signal "))
        assertTrue(SearchNormalizer.matchesNormalized("Night Échoes", "night echoes"))
        assertFalse(SearchNormalizer.matchesNormalized("Night Échoes", ""))
    }
}

package com.choom.app.core.design.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeTokensTest {

    @Test
    fun `theme ids round-trip through storage ids`() {
        assertEquals(ThemeId.NEO_BRUTALISM, ThemeId.fromStorageId("neo_brutalism"))
        assertEquals(ThemeId.CYBERPUNK, ThemeId.fromStorageId("cyberpunk"))
        assertEquals(ThemeId.NEO_BRUTALISM, ThemeId.fromStorageId("unknown_id"))
        assertEquals(ThemeId.NEO_BRUTALISM, ThemeId.fromStorageId(null))
    }

    @Test
    fun `both themes avoid pure black and preserve distinct elevation systems`() {
        val neo = tokensFor(ThemeId.NEO_BRUTALISM)
        val cyber = tokensFor(ThemeId.CYBERPUNK)

        assertFalse(neo.isDark)
        assertTrue(neo.elevation.usesHardShadow)
        assertFalse(neo.elevation.usesAmbientGlow)

        assertTrue(cyber.isDark)
        assertFalse(cyber.elevation.usesHardShadow)
        assertTrue(cyber.elevation.usesAmbientGlow)

        assertNotEquals(Color.Black, cyber.colors.background)
        assertNotEquals(Color.Black, cyber.colors.backgroundDeep)
        assertNotEquals(Color.Black, neo.colors.textPrimary)
    }
}

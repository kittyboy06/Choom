package com.choom.app.audio

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.test.core.app.ApplicationProvider
import com.choom.app.core.datastore.AppPreferences
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AudioEffectsManagerTest {

    private fun createPreferences(suffix: String): AppPreferences {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File(context.filesDir, "audio_effects_$suffix.preferences_pb").apply {
            parentFile?.mkdirs()
            delete()
        }
        val ds: DataStore<Preferences> = PreferenceDataStoreFactory.create { file }
        return AppPreferences(ds)
    }

    @Test
    fun `profile codec round-trips band levels, presets, and bass strength`() {
        val profiles = listOf(
            AudioOutputProfile("speaker", "Phone Speaker", listOf(100, -200, 300), presetIndex = 1, bassBoostStrength = 420),
            AudioOutputProfile("headphones", "Wired Headphones", listOf(-100, 0, 250), presetIndex = null, bassBoostStrength = 700)
        )

        val serialized = AudioEffectsCodec.serializeProfiles(profiles)
        val restored = AudioEffectsCodec.deserializeProfiles(serialized)

        val speaker = restored.first { it.id == "speaker" }
        assertEquals(listOf(100, -200, 300), speaker.bandLevelsMb)
        assertEquals(1, speaker.presetIndex)
        assertEquals(420, speaker.bassBoostStrength)

        val headphones = restored.first { it.id == "headphones" }
        assertEquals(listOf(-100, 0, 250), headphones.bandLevelsMb)
        assertNull(headphones.presetIndex)
        assertEquals(700, headphones.bassBoostStrength)
    }

    @Test
    fun `bypass toggle preserves stored profile values and reset zeroes curve`() = runTest {
        val manager = AudioEffectsManager(createPreferences("bypass_${System.nanoTime()}"), UnconfinedTestDispatcher())

        manager.selectProfile("headphones")
        manager.updateBandLevel(bandIndex = 0, levelMb = 600)
        manager.setBassBoostStrength(550)

        manager.setBypass(true)
        assertTrue(manager.state.value.bypassEnabled)
        assertEquals(600, manager.state.value.bandLevelsMb.first())
        assertEquals(550, manager.state.value.bassBoostStrength)

        manager.setBypass(false)
        assertFalse(manager.state.value.bypassEnabled)

        manager.resetActiveProfile()
        assertTrue(manager.state.value.bandLevelsMb.all { it == 0 })
        assertEquals(0, manager.state.value.bassBoostStrength)
    }

    @Test
    fun `output route change switches profile when autoApply is enabled`() = runTest {
        val manager = AudioEffectsManager(createPreferences("route_${System.nanoTime()}"), UnconfinedTestDispatcher())

        manager.setAutoApplyOnRouteChange(true)
        manager.onOutputRouteChanged("Bluetooth Audio")
        assertEquals("bluetooth", manager.state.value.activeProfileId)

        manager.setAutoApplyOnRouteChange(false)
        manager.onOutputRouteChanged("USB Audio Output")
        assertEquals("bluetooth", manager.state.value.activeProfileId)
        assertEquals("USB Audio Output", manager.state.value.activeRouteLabel)
    }
}

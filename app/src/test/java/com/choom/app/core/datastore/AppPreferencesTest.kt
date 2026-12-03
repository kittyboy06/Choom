package com.choom.app.core.datastore

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.choom.app.core.design.theme.ThemeId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class AppPreferencesTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `default preferences and updates round-trip cleanly`() = runTest {
        val testDispatcher = UnconfinedTestDispatcher(testScheduler)
        val dataStore = PreferenceDataStoreFactory.create(
            scope = TestScope(testDispatcher),
            produceFile = { tempFolder.newFile("test_prefs.preferences_pb") }
        )
        val prefs = AppPreferences(dataStore)

        val initial = prefs.state.first()
        assertEquals(ThemeId.CYBERPUNK, initial.themeId)
        assertFalse(initial.onboardingSeen)
        assertTrue(initial.restoreQueueOnLaunch)
        assertTrue(initial.artworkAmbienceEnabled)

        prefs.setThemeId(ThemeId.NEO_BRUTALISM)
        prefs.setOnboardingSeen(true)
        prefs.setRestoreQueueOnLaunch(false)
        prefs.setArtworkAmbienceEnabled(false)

        val updated = prefs.state.first()
        assertEquals(ThemeId.NEO_BRUTALISM, updated.themeId)
        assertTrue(updated.onboardingSeen)
        assertFalse(updated.restoreQueueOnLaunch)
        assertFalse(updated.artworkAmbienceEnabled)
    }
}

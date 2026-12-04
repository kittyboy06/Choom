package com.choom.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.choom.app.core.design.theme.ChoomTheme
import com.choom.app.core.design.theme.ThemeId
import com.choom.app.ui.navigation.ChoomNavHost
import com.choom.app.ui.state.ChoomAppUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
class ChoomScreensUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun allCoreDestinationsAndThemeSwitchRenderCleanly() {
        var state by mutableStateOf(ChoomAppUiState(onboardingSeen = false))
        var hasBatteryAccess by mutableStateOf(false)

        composeRule.setContent {
            ChoomTheme(
                themeId = state.themeId,
                reducedMotionOverride = true
            ) {
                ChoomNavHost(
                    state = state,
                    hasAudioPermission = true,
                    hasUnrestrictedBatteryAccess = hasBatteryAccess,
                    onRequestAudioPermission = {},
                    onRequestBatteryOptimization = { hasBatteryAccess = true },
                    onAddFolderClick = {},
                    onSelectTheme = { state = state.copy(themeId = it) },
                    onCompleteOnboarding = { state = state.copy(onboardingSeen = true) },
                    onPlayTrack = { id -> state = state.copy(currentTrackId = id, isPlaying = true) },
                    onTogglePlayPause = { state = state.copy(isPlaying = !state.isPlaying) },
                    onNextTrack = {},
                    onPreviousTrack = {},
                    onSeekToFraction = {},
                    onSeekToLyric = {},
                    onToggleLyricsAutoFollow = {},
                    onToggleShuffle = {},
                    onCycleRepeat = {},
                    onToggleFavorite = {},
                    onMoveQueueItem = { _, _ -> },
                    onRemoveFromQueue = {},
                    onClearQueue = {},
                    onSortChange = {},
                    onToggleFavoritesFilter = {},
                    onCreatePlaylist = { _, _ -> },
                    onSearchQueryChange = { q -> state = state.copy(searchQuery = q) },
                    onSearchCategoryChange = { c -> state = state.copy(searchCategory = c) },
                    onOpenMetadataEditor = { id ->
                        val t = state.tracks.first { it.id == id }
                        state = state.copy(
                            metadataDraft = com.choom.app.ui.model.MetadataDraft(
                                trackId = t.id,
                                title = t.title,
                                artist = t.artist,
                                album = t.album,
                                albumArtist = t.albumArtist,
                                trackNumber = t.trackNumber.toString(),
                                year = t.year.toString(),
                                filePath = t.filePath
                            )
                        )
                    },
                    onUpdateMetadataDraft = {},
                    onSaveMetadataDraft = {},
                    onToggleRestoreQueue = {},
                    onToggleArtworkAmbience = {},
                    onToggleScan = {}
                )
            }
        }

        // Multi-step Onboarding (Welcome -> Storage -> Notifications -> Battery -> Backup) -> Home
        composeRule.onNodeWithText("CHOOM").assertIsDisplayed()
        assert(state.themeId == ThemeId.NEO_BRUTALISM)
        composeRule.onNodeWithText("Next").performClick()
        composeRule.onNodeWithText("Storage permission").assertIsDisplayed()
        composeRule.onNodeWithText("Next").performClick()
        composeRule.onNodeWithText("Notification permission").assertIsDisplayed()
        composeRule.onNodeWithText("Next").performClick()
        composeRule.onNodeWithText("Unrestricted battery access").assertIsDisplayed()
        composeRule.onNodeWithText("Allow unrestricted battery").performClick()
        composeRule.onNodeWithText("Unrestricted").assertIsDisplayed()
        composeRule.onNodeWithText("Next").performClick()
        composeRule.onNodeWithText("Backup & preferences").assertIsDisplayed()
        composeRule.onNodeWithText("Continue to library").performClick()
        composeRule.onNodeWithText("Recently played").assertIsDisplayed()

        // Home -> Now Playing -> Lyrics & Queue
        composeRule.onNodeWithContentDescription("Now playing artwork").performClick()
        composeRule.onNodeWithText("Playing from album").assertIsDisplayed()
        composeRule.onNodeWithText("Lyrics").performClick()
        composeRule.onNodeWithText("Dial in the signal before the static clears").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.onNodeWithText("Queue (6)").performClick()
        composeRule.onNodeWithText("Queue").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.onNodeWithContentDescription("Close Now Playing").performClick()

        // Bottom nav: Library -> Albums -> Album Detail -> Search -> Settings -> Switch theme
        composeRule.onNodeWithText("Library").performClick()
        composeRule.onNodeWithText("Albums").performClick()
        composeRule.onNodeWithText("Analog Echoes").performClick()
        composeRule.onNodeWithText("Play all").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back to albums").performClick()
        composeRule.onNodeWithText("Analog Echoes").assertIsDisplayed()

        composeRule.onNodeWithText("Search").performClick()
        composeRule.onNodeWithText("Recent queries").assertIsDisplayed()

        composeRule.onNodeWithText("Settings").performClick()
        composeRule.onNodeWithText("Appearance").performClick()
        composeRule.onNodeWithText("Visual identity").assertIsDisplayed()
        composeRule.onNodeWithText("Cyberpunk").performClick()
        composeRule.waitForIdle()
        assert(state.themeId == ThemeId.CYBERPUNK)
    }
}

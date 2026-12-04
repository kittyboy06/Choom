package com.choom.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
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
                    onToggleArtworkAmbience = {},
                    onToggleScan = {},
                    onSubmitSearchQuery = { q ->
                        val trimmed = q.trim()
                        if (trimmed.isNotEmpty()) {
                            state = state.copy(
                                recentSearches = listOf(trimmed) + state.recentSearches.filterNot {
                                    it.equals(trimmed, ignoreCase = true)
                                }
                            )
                        }
                    },
                    onRemoveSearchHistoryItem = { q ->
                        state = state.copy(
                            recentSearches = state.recentSearches.filterNot { it.equals(q, ignoreCase = true) }
                        )
                    },
                    onClearSearchHistory = { state = state.copy(recentSearches = emptyList()) }
                )
            }
        }

        // 3-Step Onboarding (Welcome -> Combined Permissions -> Automatic Backup) -> Playing tab
        composeRule.onNodeWithText("CHOOM").assertIsDisplayed()
        assert(state.themeId == ThemeId.NEO_BRUTALISM)
        composeRule.onNodeWithText("Next").performClick()
        composeRule.onNodeWithText("Permissions").assertIsDisplayed()
        composeRule.onNodeWithText("Allow unrestricted battery").performClick()
        composeRule.onNodeWithText("Allow unrestricted battery").assertDoesNotExist()
        composeRule.onNodeWithText("Unrestricted").assertDoesNotExist()
        composeRule.onNodeWithText("Next").performClick()
        composeRule.onNodeWithText("Automatic backup").assertIsDisplayed()
        composeRule.onNodeWithText("Continue to library").performClick()

        // Playing Tab & Lyrics (centered, highlighted, timestamps & auto-follow switch hidden)
        composeRule.onNodeWithText("Playing from album").assertIsDisplayed()
        composeRule.onNodeWithText("Lyrics").performClick()
        composeRule.onNodeWithText("Dial in the signal before the static clears").assertIsDisplayed()
        composeRule.onNodeWithText("Auto-follow").assertDoesNotExist()
        composeRule.onNodeWithText("01:18").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Back").performClick()

        // Swipe left from Playing -> Queue (HorizontalPager slide navigation)
        composeRule.onNodeWithTag("main_tab_pager").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Queue: A").assertIsDisplayed()
        // Swipe right back to Playing, then navigate via bottom bar tabs
        composeRule.onNodeWithTag("main_tab_pager").performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Playing from album").assertIsDisplayed()

        fun clickBottomTab(label: String) {
            composeRule.onNode(hasText(label) and hasClickAction()).performClick()
            composeRule.waitForIdle()
        }

        // Bottom Nav Tab 2: Queue (with multi-queue dropdown)
        clickBottomTab("Queue")
        composeRule.onNodeWithText("Queue: A").assertIsDisplayed()

        // Bottom Nav Tab 3: Browse (Albums & Artists switches)
        clickBottomTab("Browse")
        composeRule.onNodeWithText("Analog Echoes").assertIsDisplayed()
        composeRule.onNodeWithText("Artists").performClick()
        composeRule.onNodeWithText("Kestrel & Tape").assertIsDisplayed()

        // Bottom Nav Tab 4: Playlists (includes All Songs)
        clickBottomTab("Playlists")
        composeRule.onNodeWithText("All Songs").assertIsDisplayed()

        // Bottom Nav Tab 5: Search (empty history initially, then search -> save -> cross delete)
        clickBottomTab("Search")
        composeRule.onNodeWithText("No search history").assertIsDisplayed()
        state = state.copy(recentSearches = listOf("Vapor"))
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Search history").assertIsDisplayed()
        composeRule.onNodeWithText("Vapor").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Remove Vapor from search history").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("No search history").assertIsDisplayed()

        // Bottom Nav Tab 6: Menu (3-column grid) -> Settings -> Appearance -> Theme switch
        clickBottomTab("Menu")
        composeRule.onNodeWithText("Equalizer").assertIsDisplayed()
        composeRule.onNodeWithText("Sleep timer").assertIsDisplayed()
        composeRule.onNodeWithText("Backup & restore").assertIsDisplayed()
        composeRule.onNodeWithText("Help & Info").assertIsDisplayed()
        composeRule.onNodeWithText("Settings").performClick()
        composeRule.onNodeWithText("Appearance").performClick()
        composeRule.onNodeWithText("Visual identity").assertIsDisplayed()
        composeRule.onNodeWithText("Cyberpunk").performClick()
        composeRule.waitForIdle()
        assert(state.themeId == ThemeId.CYBERPUNK)
    }
}

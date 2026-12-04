package com.choom.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import com.choom.app.MainActivity
import com.choom.app.core.datastore.AppPreferences
import com.choom.app.core.design.theme.ThemeId
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import javax.inject.Inject

@HiltAndroidTest
class ChoomNavHostSmokeTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createEmptyComposeRule()

    @Inject
    lateinit var appPreferences: AppPreferences

    @Before
    fun setup() {
        hiltRule.inject()
        runBlocking {
            appPreferences.setOnboardingSeen(false)
            appPreferences.setThemeId(ThemeId.NEO_BRUTALISM)
        }
    }

    @Test
    fun onboardingNavigatesToHomeAndThemeSwitchesInSettings() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.onNodeWithText("CHOOM").assertIsDisplayed()
            composeRule.onNodeWithText("Next").performClick()
            composeRule.onNodeWithText("Next").performClick()
            composeRule.onNodeWithText("Next").performClick()
            composeRule.onNodeWithText("Next").performClick()
            composeRule.onNodeWithText("Continue to library").performClick()
            composeRule.onNodeWithText("Recently played").assertIsDisplayed()

            composeRule.onNodeWithText("Settings").performClick()
            composeRule.onNodeWithText("Appearance").performClick()
            composeRule.onNodeWithText("Visual identity").assertIsDisplayed()
            composeRule.onNodeWithText("Cyberpunk").performClick()
            composeRule.onNodeWithText("Neo-Brutalism").performClick()
        }
    }
}

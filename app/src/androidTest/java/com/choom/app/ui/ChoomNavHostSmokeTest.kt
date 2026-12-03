package com.choom.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.choom.app.MainActivity
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@HiltAndroidTest
class ChoomNavHostSmokeTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setup() {
        hiltRule.inject()
    }

    @Test
    fun onboardingNavigatesToHomeAndThemeSwitchesInSettings() {
        composeRule.onNodeWithText("CHOOM").assertIsDisplayed()
        composeRule.onNodeWithText("Continue to library").performClick()
        composeRule.onNodeWithText("Recently played").assertIsDisplayed()

        composeRule.onNodeWithText("Settings").performClick()
        composeRule.onNodeWithText("Visual identity").assertIsDisplayed()
        composeRule.onNodeWithText("Neo-Brutalism").performClick()
        composeRule.onNodeWithText("Cyberpunk").performClick()
    }
}

package com.playfulnotes.myfirstpiano

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class MyFirstPianoUiTest {
  @get:Rule
  val composeRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun homeScreen_launchesAndNavigatesToFreePlayWithFullscreenToggle() {
    composeRule.onNodeWithText("My First Piano").assertIsDisplayed()
    // Open Free Piano (handles English default)
    composeRule.onNodeWithText("Free Piano").performClick()
    composeRule.waitForIdle()
    // Fullscreen toggle is directly visible on the play screen outside Settings
    composeRule.onNodeWithContentDescription("Fullscreen").assertIsDisplayed()
  }
}

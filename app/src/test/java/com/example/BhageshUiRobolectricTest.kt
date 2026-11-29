package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.ui.theme.BhageshMusicTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BhageshUiRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun `navigation tabs switch cleanly between discover search and library`() {
    val app = ApplicationProvider.getApplicationContext<BhageshMusicApp>()
    val vm =
      MusicPlayerViewModel(
        repository = app.container.repository,
        playbackController = app.container.playbackController,
      )

    composeTestRule.setContent { BhageshMusicTheme { BhageshMusicRoot(viewModel = vm) } }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("discover_screen").assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_search").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("search_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("search_input").assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_library").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("library_screen").assertIsDisplayed()
  }
}

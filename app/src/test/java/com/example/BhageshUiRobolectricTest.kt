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
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BhageshUiRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun `main activity starts cleanly without service binding crash`() {
    val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
    val activity = controller.get()
    assert(activity.title.isNotEmpty() || activity.application is BhageshMusicApp)
    controller.pause().stop().destroy()
  }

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

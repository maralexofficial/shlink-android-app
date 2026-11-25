package xyz.maralex.linkpilot

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test

class LinkPilotAppTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun launchShowsWelcomeAndConnectionPlaceholder() {
        composeRule.onNodeWithText("Deine Links. Deine Kontrolle.").assertIsDisplayed()
        composeRule.onNodeWithText("Verbindungen").assertIsDisplayed()
        composeRule.onNodeWithText("Noch keine Verbindung eingerichtet").assertIsDisplayed()
    }
}

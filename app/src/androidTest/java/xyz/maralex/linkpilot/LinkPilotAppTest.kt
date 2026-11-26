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
    fun firstLaunchShowsGuidedInstanceSetup() {
        composeRule.onNodeWithText("Willkommen bei LinkPilot").assertIsDisplayed()
        composeRule.onNodeWithText("1. Instanz verbinden").assertIsDisplayed()
        composeRule.onNodeWithText("Profilname").assertIsDisplayed()
        composeRule.onNodeWithText("Instanz speichern und verbinden").assertIsDisplayed()
    }
}

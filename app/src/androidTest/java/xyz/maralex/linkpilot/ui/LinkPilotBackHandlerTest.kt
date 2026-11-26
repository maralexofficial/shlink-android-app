package xyz.maralex.linkpilot.ui

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import kotlinx.coroutines.launch
import org.junit.Rule
import org.junit.Test

class LinkPilotBackHandlerTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun backClosesDrawerBeforeNavigatingToPreviousDestination() {
        composeRule.setContent {
            val drawerState = rememberDrawerState(DrawerValue.Closed)
            val scope = rememberCoroutineScope()
            var navigation by remember {
                mutableStateOf(
                    AppNavigationState.root(hasActiveProfile = true)
                        .navigate(AppDestination.SHORT_URLS),
                )
            }
            val dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

            LinkPilotBackHandler(
                drawerState = drawerState,
                canNavigateBack = navigation.canGoBack,
                onNavigateBack = { navigation = navigation.pop() },
            )

            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet { Text("Navigation drawer content") }
                },
            ) {
                Column {
                    Text(navigation.current.name)
                    Text(if (drawerState.isOpen) "Drawer open" else "Drawer closed")
                    Button(onClick = { scope.launch { drawerState.open() } }) {
                        Text("Open drawer")
                    }
                    Button(onClick = { dispatcher?.onBackPressed() }) {
                        Text("Dispatch system back")
                    }
                }
            }
        }

        composeRule.onNodeWithText("SHORT_URLS").assertIsDisplayed()
        composeRule.onNodeWithText("Open drawer").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Drawer open").assertIsDisplayed()

        composeRule.onNodeWithText("Dispatch system back").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Drawer closed").assertIsDisplayed()
        composeRule.onNodeWithText("SHORT_URLS").assertIsDisplayed()

        composeRule.onNodeWithText("Dispatch system back").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("DASHBOARD").assertIsDisplayed()
    }
}

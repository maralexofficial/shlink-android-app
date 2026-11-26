package xyz.maralex.linkpilot.ui

import androidx.activity.compose.BackHandler
import androidx.compose.material3.DrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

/**
 * Gives the modal drawer first priority for Android back, then delegates to
 * the app's own destination history. At the root, the platform dispatcher is
 * left unconsumed so Android can finish the Activity normally.
 */
@Composable
internal fun LinkPilotBackHandler(
    drawerState: DrawerState,
    canNavigateBack: Boolean,
    onNavigateBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    BackHandler(enabled = drawerState.isOpen || canNavigateBack) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            onNavigateBack()
        }
    }
}

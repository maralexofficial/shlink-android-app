package xyz.maralex.linkpilot.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppNavigationStateTest {
    @Test
    fun activeProfileStartsAtDashboard() {
        val state = AppNavigationState.root(hasActiveProfile = true)

        assertEquals(AppDestination.DASHBOARD, state.current)
        assertFalse(state.canGoBack)
    }

    @Test
    fun missingProfileStartsAtInstanceManager() {
        val state = AppNavigationState.root(hasActiveProfile = false)

        assertEquals(AppDestination.INSTANCE_MANAGER, state.current)
        assertFalse(state.canGoBack)
    }

    @Test
    fun navigatingAddsDestinationAndBackRestoresPreviousDestination() {
        val root = AppNavigationState.root(hasActiveProfile = true)
        val shortUrls = root.navigate(AppDestination.SHORT_URLS)
        val domains = shortUrls.navigate(AppDestination.DOMAINS)

        assertEquals(AppDestination.DOMAINS, domains.current)
        assertTrue(domains.canGoBack)
        assertEquals(AppDestination.SHORT_URLS, domains.pop().current)
        assertEquals(AppDestination.DASHBOARD, domains.pop().pop().current)
    }

    @Test
    fun navigatingToCurrentDestinationDoesNotCreateDuplicateHistoryEntry() {
        val state = AppNavigationState.root(hasActiveProfile = true)
            .navigate(AppDestination.SHORT_URLS)
            .navigate(AppDestination.SHORT_URLS)

        assertEquals(listOf(AppDestination.DASHBOARD, AppDestination.SHORT_URLS), state.destinations)
    }

    @Test
    fun backAtRootKeepsRootDestination() {
        val root = AppNavigationState.root(hasActiveProfile = true)

        assertEquals(root, root.pop())
    }
}

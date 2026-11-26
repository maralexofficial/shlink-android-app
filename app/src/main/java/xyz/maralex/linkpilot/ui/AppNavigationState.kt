package xyz.maralex.linkpilot.ui

/**
 * The app's in-memory navigation history. The first destination is the root
 * for the currently active connection profile.
 */
internal enum class AppDestination {
    DASHBOARD,
    SHORT_URLS,
    DOMAINS,
    TAGS,
    INSTANCE_MANAGER,
    INSTANCE_SETTINGS,
    SETTINGS,
}

internal data class AppNavigationState private constructor(
    val destinations: List<AppDestination>,
) {
    val current: AppDestination
        get() = destinations.last()

    val canGoBack: Boolean
        get() = destinations.size > 1

    fun navigate(destination: AppDestination): AppNavigationState =
        if (current == destination) this else copy(destinations = destinations + destination)

    fun pop(): AppNavigationState =
        if (canGoBack) copy(destinations = destinations.dropLast(1)) else this

    companion object {
        fun root(hasActiveProfile: Boolean): AppNavigationState = AppNavigationState(
            listOf(if (hasActiveProfile) AppDestination.DASHBOARD else AppDestination.INSTANCE_MANAGER),
        )
    }
}

package xyz.maralex.linkpilot.ui

/**
 * The app's navigation destinations. The first destination is the root
 * for the currently active connection profile.
 *
 * Detail destinations carry their identity (short code + domain) so the
 * navigation history stays a plain list of values: pushing the same detail
 * twice is a no-op, and popping returns to the list screen.
 */
internal sealed interface AppDestination {
    data object DASHBOARD : AppDestination
    data object SHORT_URLS : AppDestination
    data object DOMAINS : AppDestination
    data object TAGS : AppDestination
    data object INSTANCE_MANAGER : AppDestination
    data object INSTANCE_SETTINGS : AppDestination
    data object SETTINGS : AppDestination

    /**
     * Full-screen detail of one short URL. The domain is part of the identity
     * because the same short code can exist on different domains.
     */
    data class ShortUrlDetail(val shortCode: String, val domain: String?) : AppDestination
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

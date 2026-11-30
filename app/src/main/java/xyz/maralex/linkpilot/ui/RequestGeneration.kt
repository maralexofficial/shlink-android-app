package xyz.maralex.linkpilot.ui

/**
 * Tracks the newest request in a presentation workflow.
 *
 * The ViewModel remains responsible for cancelling jobs and publishing state;
 * this helper only answers whether a result still belongs to the latest request.
 */
internal class RequestGeneration {
    private var generation = 0L

    @Synchronized
    fun next(): Long = ++generation

    @Synchronized
    fun isCurrent(candidate: Long): Boolean = candidate == generation
}

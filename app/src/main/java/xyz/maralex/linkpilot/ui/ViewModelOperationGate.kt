package xyz.maralex.linkpilot.ui

/**
 * Synchronous gate for ViewModel operations that must not overlap.
 *
 * Reserve before launching a coroutine and release from its finally block.
 * This intentionally does not own coroutine jobs or UI state.
 */
internal class ViewModelOperationGate {
    private var reserved = false

    @Synchronized
    fun tryAcquire(): Boolean {
        if (reserved) return false
        reserved = true
        return true
    }

    @Synchronized
    fun release() {
        reserved = false
    }
}

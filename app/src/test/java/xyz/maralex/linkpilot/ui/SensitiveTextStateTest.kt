package xyz.maralex.linkpilot.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class SensitiveTextStateTest {
    @Test fun clearRemovesSensitiveInputFromState() {
        val state = SensitiveTextState()
        state.update("test-api-key")
        state.clear()
        assertEquals("", state.value)
    }

    @Test fun clearIsSafeWhenAlreadyEmpty() {
        val state = SensitiveTextState()
        state.clear()
        assertEquals("", state.value)
    }
}

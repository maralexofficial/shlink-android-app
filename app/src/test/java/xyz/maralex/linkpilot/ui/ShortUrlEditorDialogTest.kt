package xyz.maralex.linkpilot.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * JVM unit tests for the pure helpers of the create wizard. The dialog
 * itself is a @Composable and is not unit-tested here; the label logic that
 * decides what the user sees is extracted into [resolveDefaultDomainLabel]
 * precisely so it can be tested without Compose.
 */
class ShortUrlEditorDialogTest {

    @Test
    fun nullDefaultDomainReturnsPlainLabel() {
        assertEquals(
            "Standard-Domain",
            resolveDefaultDomainLabel(null, "Standard-Domain"),
        )
    }

    @Test
    fun blankDefaultDomainReturnsPlainLabel() {
        assertEquals(
            "Standard-Domain",
            resolveDefaultDomainLabel("   ", "Standard-Domain"),
        )
    }

    @Test
    fun knownDefaultDomainIsAppendedInParentheses() {
        assertEquals(
            "Standard-Domain (s.maralex.xyz)",
            resolveDefaultDomainLabel("s.maralex.xyz", "Standard-Domain"),
        )
    }

    @Test
    fun labelTextIsPassedThroughUnchanged() {
        assertEquals(
            "Use default domain (example.com)",
            resolveDefaultDomainLabel("example.com", "Use default domain"),
        )
    }
}

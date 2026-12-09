package xyz.maralex.linkpilot

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Mirrors ThemeModeTest: storage round-trip plus the scale-factor contract
 * the designsystem scaling relies on.
 */
class FontSizeTest {

    @Test
    fun storedValuesRoundTripAndUnknownValuesFallBackToStandard() {
        FontSize.entries.forEach { size ->
            assertEquals(size, FontSize.fromStorage(size.storageValue))
        }
        assertEquals(FontSize.STANDARD, FontSize.fromStorage(null))
        assertEquals(FontSize.STANDARD, FontSize.fromStorage("unknown"))
    }

    @Test
    fun scaleFactorsAreAsSpecified() {
        assertEquals(0.88f, FontSize.COMPACT.scaleFactor, 0.001f)
        assertEquals(1.0f, FontSize.STANDARD.scaleFactor, 0.001f)
        assertEquals(1.12f, FontSize.LARGE.scaleFactor, 0.001f)
    }
}

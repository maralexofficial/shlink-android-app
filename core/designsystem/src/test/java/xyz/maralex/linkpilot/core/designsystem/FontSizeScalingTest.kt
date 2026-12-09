package xyz.maralex.linkpilot.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Test
import xyz.maralex.linkpilot.FontSize

/**
 * JVM unit tests for the font-size scaling.
 *
 * Note on the test environment: [scaledTypography] builds on `Typography()`,
 * whose defaults are pure Kotlin data (TextStyle / FontFamily.GenericFontFamily)
 * with no Android framework access, so constructing it in a plain JVM unit test
 * is expected to work without Robolectric. This was NOT verified here (no JDK /
 * Android SDK in this VM, no build was run). If the runner reports a
 * stubbed-Android-class error from Typography(), keep the [scaleFontSize] tests
 * below (they only touch [TextUnit], which is pure) and move the
 * [scaledTypography] assertions to a Robolectric test.
 *
 * BUILD NOTE: the designsystem module has no test dependency at HEAD; add
 * `testImplementation(libs.junit)` to core/designsystem/build.gradle.kts.
 */
class FontSizeScalingTest {

    @Test
    fun standardUsesReducedBaseSizes() {
        val typography = scaledTypography(FontSize.STANDARD)
        assertEquals(28.sp, typography.headlineLarge.fontSize)
        assertEquals(24.sp, typography.headlineMedium.fontSize)
        assertEquals(20.sp, typography.headlineSmall.fontSize)
        assertEquals(18.sp, typography.titleLarge.fontSize)
        assertEquals(15.sp, typography.bodyLarge.fontSize)
        // Untouched stock sizes.
        assertEquals(14.sp, typography.bodyMedium.fontSize)
        assertEquals(12.sp, typography.bodySmall.fontSize)
        assertEquals(16.sp, typography.titleMedium.fontSize)
        assertEquals(14.sp, typography.titleSmall.fontSize)
        assertEquals(14.sp, typography.labelLarge.fontSize)
        assertEquals(12.sp, typography.labelMedium.fontSize)
        assertEquals(11.sp, typography.labelSmall.fontSize)
        assertEquals(57.sp, typography.displayLarge.fontSize)
        assertEquals(45.sp, typography.displayMedium.fontSize)
        assertEquals(36.sp, typography.displaySmall.fontSize)
    }

    @Test
    fun compactScalesBaseSizesBy088() {
        val typography = scaledTypography(FontSize.COMPACT)
        // 18 * 0.88 = 15.84, 20 * 0.88 = 17.6, 28 * 0.88 = 24.64
        assertSpEquals(15.84f, typography.titleLarge.fontSize)
        assertSpEquals(17.6f, typography.headlineSmall.fontSize)
        assertSpEquals(24.64f, typography.headlineLarge.fontSize)
        assertSpEquals(13.2f, typography.bodyLarge.fontSize)
    }

    @Test
    fun largeScalesBaseSizesBy112AndCapsHeadlineLargeAt32() {
        val typography = scaledTypography(FontSize.LARGE)
        // 18 * 1.12 = 20.16, 20 * 1.12 = 22.4, 28 * 1.12 = 31.36 (below the 32sp cap)
        assertSpEquals(20.16f, typography.titleLarge.fontSize)
        assertSpEquals(22.4f, typography.headlineSmall.fontSize)
        assertSpEquals(31.36f, typography.headlineLarge.fontSize)
        assertSpEquals(16.8f, typography.bodyLarge.fontSize)
    }

    @Test
    fun weightsLineHeightsAndLetterSpacingArePreserved() {
        val stock = Typography()
        FontSize.entries.forEach { size ->
            val typography = scaledTypography(size)
            assertEquals(FontWeight.Bold, typography.headlineLarge.fontWeight)
            assertEquals(FontWeight.Bold, typography.headlineSmall.fontWeight)
            assertEquals(FontWeight.SemiBold, typography.titleLarge.fontWeight)
            assertEquals(FontWeight.SemiBold, typography.labelLarge.fontWeight)
            assertEquals(stock.titleLarge.lineHeight, typography.titleLarge.lineHeight)
            assertEquals(stock.headlineLarge.lineHeight, typography.headlineLarge.lineHeight)
            assertEquals(stock.bodyLarge.lineHeight, typography.bodyLarge.lineHeight)
            assertEquals(stock.titleLarge.letterSpacing, typography.titleLarge.letterSpacing)
        }
    }

    @Test
    fun scaleFontSizeIsPureTextUnitMath() {
        assertSpEquals(15.84f, scaleFontSize(18.sp, 0.88f))
        assertSpEquals(20.16f, scaleFontSize(18.sp, 1.12f))
        assertSpEquals(18f, scaleFontSize(18.sp, 1.0f))
        // Unspecified stays unspecified (never becomes 0sp/NaN).
        assertEquals(TextUnit.Unspecified, scaleFontSize(TextUnit.Unspecified, 0.88f))
    }

    private fun assertSpEquals(expectedSp: Float, actual: TextUnit) {
        assertEquals(expectedSp, actual.value, 0.01f)
    }
}

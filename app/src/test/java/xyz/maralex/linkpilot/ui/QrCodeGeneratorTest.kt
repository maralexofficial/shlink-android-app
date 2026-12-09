package xyz.maralex.linkpilot.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM unit tests for [QrCodeGenerator]. Only the pure ZXing step
 * ([QrCodeGenerator.encodeMatrix]) is tested here: [QrCodeGenerator.generate]
 * additionally renders an `android.graphics.Bitmap`, which cannot run in a
 * plain JVM unit test (the android.jar stubs throw). The one exception is
 * blank input, which returns null before any Bitmap is touched.
 */
class QrCodeGeneratorTest {

    @Test
    fun nonBlankTextProducesMatrixOfRequestedSize() {
        val matrix = QrCodeGenerator.encodeMatrix("https://s.maralex.xyz/abc123", 512)

        assertNotNull(matrix)
        assertEquals(512, matrix!!.width)
        assertEquals(512, matrix.height)
    }

    @Test
    fun matrixRespectsRequestedSize() {
        val matrix = QrCodeGenerator.encodeMatrix("https://s.maralex.xyz/abc123", 256)

        assertNotNull(matrix)
        assertEquals(256, matrix!!.width)
        assertEquals(256, matrix.height)
    }

    @Test
    fun matrixHasQuietZoneAndRealModules() {
        val size = 256
        val matrix = QrCodeGenerator.encodeMatrix("https://s.maralex.xyz/abc123", size)!!

        // Quiet zone: the outer rows and columns must be empty (white).
        for (i in 0 until size) {
            assertFalse("top quiet-zone row must be empty", matrix[i, 0])
            assertFalse("bottom quiet-zone row must be empty", matrix[i, size - 1])
            assertFalse("left quiet-zone column must be empty", matrix[0, i])
            assertFalse("right quiet-zone column must be empty", matrix[size - 1, i])
        }
        // And the code must contain actual black modules.
        var blackModules = 0
        for (x in 0 until size) {
            for (y in 0 until size) {
                if (matrix[x, y]) blackModules++
            }
        }
        assertTrue("matrix must contain black modules", blackModules > 0)
    }

    @Test
    fun blankTextReturnsNull() {
        assertNull(QrCodeGenerator.encodeMatrix("", 512))
        assertNull(QrCodeGenerator.encodeMatrix("   ", 512))
        assertNull(QrCodeGenerator.encodeMatrix("\n\t", 512))
    }

    @Test
    fun generateReturnsNullForBlankTextWithoutTouchingBitmap() {
        // Safe on the JVM: blank input returns null before any Bitmap is created.
        assertNull(QrCodeGenerator.generate(""))
        assertNull(QrCodeGenerator.generate("   "))
    }

    @Test
    fun encodingIsDeterministicForSameInput() {
        val first = QrCodeGenerator.encodeMatrix("https://s.maralex.xyz/abc123", 256)!!
        val second = QrCodeGenerator.encodeMatrix("https://s.maralex.xyz/abc123", 256)!!

        assertEquals(first.width, second.width)
        assertEquals(first.height, second.height)
        for (x in 0 until first.width) {
            for (y in 0 until first.height) {
                assertEquals("module ($x, $y) must be identical", first[x, y], second[x, y])
            }
        }
    }

    @Test
    fun differentTextsProduceDifferentMatrices() {
        val first = QrCodeGenerator.encodeMatrix("https://s.maralex.xyz/abc123", 256)!!
        val second = QrCodeGenerator.encodeMatrix("https://s.maralex.xyz/xyz789", 256)!!

        var differences = 0
        for (x in 0 until first.width) {
            for (y in 0 until first.height) {
                if (first[x, y] != second[x, y]) differences++
            }
        }
        assertTrue("different texts must encode differently", differences > 0)
    }
}

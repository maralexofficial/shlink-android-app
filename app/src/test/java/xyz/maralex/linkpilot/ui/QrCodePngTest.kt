package xyz.maralex.linkpilot.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import javax.imageio.ImageIO

/**
 * JVM unit tests for [QrCodePng]. The PNG bytes are decoded again with
 * `javax.imageio` so the tests prove the output is a real, readable PNG
 * whose pixels match the encoded matrix — not just a well-formed header.
 * The MediaStore write itself ([saveQrCodeToGallery]) needs a real
 * `ContentResolver` and is therefore not covered here; it only moves
 * bytes that this unit produced.
 */
class QrCodePngTest {

    private fun encodeSample(): ByteArray {
        val matrix = QrCodeGenerator.encodeMatrix("https://s.maralex.xyz/abc123", 256)!!
        return QrCodePng.encode(matrix)!!
    }

    @Test
    fun encodedBytesStartWithPngSignature() {
        val png = encodeSample()

        val expected = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
        )
        for (i in expected.indices) {
            assertEquals("signature byte $i", expected[i], png[i])
        }
    }

    @Test
    fun decodedImageHasMatrixDimensionsAndMatchingPixels() {
        val size = 256
        val matrix = QrCodeGenerator.encodeMatrix("https://s.maralex.xyz/abc123", size)!!
        val png = QrCodePng.encode(matrix)!!

        val image = ImageIO.read(ByteArrayInputStream(png))
        assertNotNull("PNG must decode with ImageIO", image)
        assertEquals(size, image!!.width)
        assertEquals(size, image.height)
        // Spot-check pixels across the image: black where the matrix is
        // set, white where it is not (opaque ARGB).
        val samples = listOf(
            0 to 0, size / 4 to size / 4, size / 2 to size / 2,
            3 * size / 4 to 3 * size / 4, size - 1 to size - 1,
            size / 2 to size / 4, size / 4 to size / 2,
        )
        for ((x, y) in samples) {
            val expected = if (matrix[x, y]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
            assertEquals("pixel ($x, $y)", expected, image.getRGB(x, y))
        }
    }

    @Test
    fun encodingIsDeterministic() {
        val matrix = QrCodeGenerator.encodeMatrix("https://s.maralex.xyz/abc123", 128)!!

        val first = QrCodePng.encode(matrix)!!
        val second = QrCodePng.encode(matrix)!!
        assertEquals(first.size, second.size)
        assertTrue(first.contentEquals(second))
    }

    @Test
    fun differentMatricesEncodeToDifferentPngs() {
        val first = QrCodePng.encode(
            QrCodeGenerator.encodeMatrix("https://s.maralex.xyz/abc123", 128)!!,
        )!!
        val second = QrCodePng.encode(
            QrCodeGenerator.encodeMatrix("https://s.maralex.xyz/xyz789", 128)!!,
        )!!

        assertTrue(!first.contentEquals(second))
    }

    @Test
    fun fileNameUsesShortCode() {
        assertEquals("linkpilot-abc123.png", QrCodePng.fileName("abc123"))
        assertEquals("linkpilot-my-link_1.png", QrCodePng.fileName("my-link_1"))
    }

    @Test
    fun fileNameSanitizesUnsafeCharacters() {
        assertEquals("linkpilot-a-b-c.png", QrCodePng.fileName("a/b c"))
        assertEquals("linkpilot-a-b-c-d.png", QrCodePng.fileName("a?b=c&d"))
        assertEquals("linkpilot-abc.png", QrCodePng.fileName("...abc..."))
    }

    @Test
    fun fileNameFallsBackForBlankOrUnusableShortCode() {
        assertEquals("linkpilot-qr.png", QrCodePng.fileName(""))
        assertEquals("linkpilot-qr.png", QrCodePng.fileName("   "))
        assertEquals("linkpilot-qr.png", QrCodePng.fileName("///"))
        assertEquals("linkpilot-qr.png", QrCodePng.fileName("..."))
    }

    @Test
    fun fileNameIsCappedForVeryLongShortCodes() {
        val long = "a".repeat(200)

        val name = QrCodePng.fileName(long)
        assertTrue("file name must stay short", name.length <= "linkpilot-".length + 64 + ".png".length)
        assertTrue(name.startsWith("linkpilot-"))
        assertTrue(name.endsWith(".png"))
    }

    @Test
    fun mediaStoreConstantsArePngInPicturesAlbum() {
        assertEquals("image/png", QrCodePng.MIME_TYPE)
        assertEquals("Pictures/LinkPilot", QrCodePng.RELATIVE_PATH)
    }
}

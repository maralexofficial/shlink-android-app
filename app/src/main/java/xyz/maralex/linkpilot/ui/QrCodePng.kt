package xyz.maralex.linkpilot.ui

import com.google.zxing.common.BitMatrix
import java.io.ByteArrayOutputStream
import java.util.zip.CRC32
import java.util.zip.Deflater

/**
 * Pure QR-code PNG encoding and gallery file naming.
 *
 * This file deliberately uses no Android classes, so it can be unit-tested
 * on the plain JVM: [encode] turns a ZXing [BitMatrix] into PNG bytes
 * (grayscale, black modules on white), and [fileName] derives a safe
 * gallery file name from a short code. The only Android part of saving —
 * writing the bytes into the gallery via MediaStore — lives in the thin
 * [saveQrCodeToGallery] helper and is not covered here.
 *
 * The PNG bytes produced here are the same code the detail screen shows:
 * the call site re-encodes the short URL with [QrCodeGenerator.encodeMatrix]
 * at the same size the displayed bitmap uses (512), so the saved image
 * matches the QR code on screen.
 */
object QrCodePng {

    /** MIME type stored with the MediaStore row. */
    const val MIME_TYPE = "image/png"

    /**
     * Gallery folder, relative to the primary shared storage root.
     * MediaStore creates the `LinkPilot` album inside Pictures.
     */
    const val RELATIVE_PATH = "Pictures/LinkPilot"

    private val PNG_SIGNATURE = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
    )
    private const val MAX_FILE_NAME_BASE_LENGTH = 64

    /**
     * File name for the saved QR code, e.g. `linkpilot-abc123.png`.
     *
     * The short code is sanitized for a file name: runs of characters
     * outside `[A-Za-z0-9._-]` become a single `-`, leading/trailing `-`
     * and `.` are trimmed, and the base is capped at
     * [MAX_FILE_NAME_BASE_LENGTH] characters. A short code that leaves
     * nothing usable behind falls back to `linkpilot-qr.png`.
     */
    fun fileName(shortCode: String): String {
        val sanitized = shortCode.trim()
            .replace(Regex("[^A-Za-z0-9._-]+"), "-")
            .trim('-', '.')
            .take(MAX_FILE_NAME_BASE_LENGTH)
            .trimEnd('-', '.')
        val base = sanitized.ifBlank { "qr" }
        return "linkpilot-$base.png"
    }

    /**
     * Encodes [matrix] as PNG bytes (8-bit grayscale, color type 0):
     * black modules become 0, white modules 255, one unfiltered scanline
     * per row. Returns null for a degenerate matrix (zero width/height).
     */
    fun encode(matrix: BitMatrix): ByteArray? {
        val width = matrix.width
        val height = matrix.height
        if (width <= 0 || height <= 0) return null

        // Raw image data: filter byte 0 (none) + one gray byte per pixel.
        val raw = ByteArray((width + 1) * height)
        for (y in 0 until height) {
            val rowStart = y * (width + 1)
            raw[rowStart] = 0
            for (x in 0 until width) {
                raw[rowStart + 1 + x] = if (matrix[x, y]) 0.toByte() else 0xFF.toByte()
            }
        }
        val compressed = ByteArrayOutputStream().also { out ->
            val deflater = Deflater()
            deflater.setInput(raw)
            deflater.finish()
            val buffer = ByteArray(8192)
            while (!deflater.finished()) {
                out.write(buffer, 0, deflater.deflate(buffer))
            }
            deflater.end()
        }.toByteArray()

        val png = ByteArrayOutputStream()
        png.write(PNG_SIGNATURE)
        writeChunk(png, "IHDR", ihdrData(width, height))
        writeChunk(png, "IDAT", compressed)
        writeChunk(png, "IEND", ByteArray(0))
        return png.toByteArray()
    }

    /** IHDR payload: width, height, bit depth 8, color type 0 (grayscale). */
    private fun ihdrData(width: Int, height: Int): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(intBytes(width))
        out.write(intBytes(height))
        out.write(byteArrayOf(8, 0, 0, 0, 0))
        return out.toByteArray()
    }

    private fun writeChunk(out: ByteArrayOutputStream, type: String, data: ByteArray) {
        val typeBytes = type.toByteArray(Charsets.US_ASCII)
        out.write(intBytes(data.size))
        out.write(typeBytes)
        out.write(data)
        val crc = CRC32()
        crc.update(typeBytes)
        crc.update(data)
        out.write(intBytes(crc.value.toInt()))
    }

    private fun intBytes(value: Int): ByteArray = byteArrayOf(
        (value ushr 24).toByte(),
        (value ushr 16).toByte(),
        (value ushr 8).toByte(),
        value.toByte(),
    )
}

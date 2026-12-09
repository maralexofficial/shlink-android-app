package xyz.maralex.linkpilot.ui

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.WriterException
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/**
 * Generates QR codes locally on the device with ZXing.
 *
 * Local generation is deliberate: Shlink removed its server-side QR code
 * endpoint in Shlink 5.0, so there is no server QR call to make. No network
 * access, no new permissions, and the encoded text never leaves the device.
 *
 * Testability split: [encodeMatrix] is pure ZXing (no Android classes) and is
 * covered by JVM unit tests. [generate] only adds the [BitMatrix] -> [Bitmap]
 * rendering, which needs `android.graphics.Bitmap` and therefore cannot run
 * in a plain JVM unit test (it needs Robolectric or an instrumentation test).
 */
object QrCodeGenerator {

    private const val DEFAULT_MARGIN_MODULES = 2

    /**
     * Renders the QR code for [text] as a [Bitmap], or null when [text] is
     * blank or ZXing cannot encode it.
     *
     * Black modules on a white background, error correction level M and a
     * quiet zone of [DEFAULT_MARGIN_MODULES] modules.
     */
    fun generate(text: String, size: Int = 512): Bitmap? {
        val matrix = encodeMatrix(text, size) ?: return null
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        for (x in 0 until size) {
            for (y in 0 until size) {
                bitmap.setPixel(x, y, if (matrix[x, y]) Color.BLACK else Color.WHITE)
            }
        }
        return bitmap
    }

    /**
     * Pure ZXing encoding step, without any Android classes, so it can be
     * unit-tested on the JVM. Returns null for blank text or when ZXing
     * throws a [WriterException] (e.g. text too long for a QR code).
     */
    internal fun encodeMatrix(text: String, size: Int): BitMatrix? {
        if (text.isBlank()) return null
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to DEFAULT_MARGIN_MODULES,
            EncodeHintType.CHARACTER_SET to "UTF-8",
        )
        return try {
            QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints)
        } catch (e: WriterException) {
            null
        }
    }
}

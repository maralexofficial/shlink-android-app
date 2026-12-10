package xyz.maralex.linkpilot.ui

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.MediaStore

/**
 * Writes already-encoded PNG bytes into the gallery via MediaStore.
 *
 * Scoped storage: the app inserts its own row into
 * `MediaStore.Images.Media`, so no storage permission is needed on
 * Android 10 or newer — and no legacy `WRITE_EXTERNAL_STORAGE`
 * permission is declared. The image lands in the `LinkPilot` album
 * inside Pictures ([QrCodePng.RELATIVE_PATH]).
 *
 * The PNG bytes and the file name come from the pure [QrCodePng] unit;
 * this function only performs the MediaStore insert and the stream
 * write. It never throws: any failure (no row, no stream, write
 * error) returns false and removes a partially created row, so a
 * failed save leaves no empty gallery entry behind.
 */
fun saveQrCodeToGallery(context: Context, pngBytes: ByteArray, fileName: String): Boolean {
    if (pngBytes.isEmpty() || fileName.isBlank()) return false
    val resolver = context.contentResolver
    var uri: Uri? = null
    return try {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, QrCodePng.MIME_TYPE)
            put(MediaStore.MediaColumns.RELATIVE_PATH, QrCodePng.RELATIVE_PATH)
        }
        uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return false
        val stream = resolver.openOutputStream(uri)
        if (stream == null) {
            resolver.delete(uri, null, null)
            return false
        }
        stream.use { it.write(pngBytes) }
        true
    } catch (e: Exception) {
        uri?.let { failed -> runCatching { resolver.delete(failed, null, null) } }
        false
    }
}

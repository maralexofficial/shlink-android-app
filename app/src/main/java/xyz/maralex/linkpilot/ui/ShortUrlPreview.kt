package xyz.maralex.linkpilot.ui

import xyz.maralex.linkpilot.LocalLocaleStrings
import android.graphics.Bitmap
import android.webkit.WebView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import xyz.maralex.linkpilot.domain.shorturl.*

internal fun UrlPreview(url: String) {
    val strings = LocalLocaleStrings.current
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val preview by produceState(initialValue = UrlPreviewState(loading = true), key1 = url) {
        value = UrlPreviewState(loading = true)
        val bitmap = runCatching { UrlPreviewCache.load(context, url) }.getOrNull()
        value = UrlPreviewState(bitmap = bitmap, loading = false)
    }
    val previewBitmap = preview.bitmap
    Box(
        modifier = Modifier
            .size(width = 112.dp, height = 76.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable {
                runCatching { uriHandler.openUri(url) }
            }
            .semantics { contentDescription = strings["short_urls.openTarget"] },
        contentAlignment = Alignment.Center,
    ) {
        when {
            previewBitmap != null -> Image(
                bitmap = previewBitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            preview.loading -> CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary,
            )
            else -> Text(strings["short_urls.webPreview"], style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private data class UrlPreviewState(
    val bitmap: Bitmap? = null,
    val loading: Boolean,
)

/**
 * Generates small, JavaScript-disabled, cookie-free WebView snapshots on demand.
 * Work is lazy (only composed cards request it), serialized, time-limited and disk-cached.
 * Preview failures never affect the Short URL list or its loading state.
 */

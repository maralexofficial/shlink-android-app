package xyz.maralex.linkpilot.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import xyz.maralex.linkpilot.domain.shorturl.*

internal object UrlPreviewCache {
    private const val PREVIEW_WIDTH = 480
    private const val PREVIEW_HEIGHT = 300
    private const val CACHE_TTL_MS = 7L * 24 * 60 * 60 * 1000
    private const val MAX_CACHE_BYTES = 40L * 1024 * 1024
    private val renderSemaphore = Semaphore(1)
    private val cachePolicyLock = Any()
    private const val CACHE_POLICY_VERSION = "2"

    suspend fun load(context: android.content.Context, url: String): Bitmap? {
        val parsed = runCatching { Uri.parse(url) }.getOrNull() ?: return null
        if (parsed.scheme !in setOf("http", "https") || parsed.host.isNullOrBlank()) return null

        val cacheDirectory = File(context.cacheDir, "url-previews")
        withContext(Dispatchers.IO) { ensureCachePolicy(cacheDirectory) }
        val cacheable = isCacheableUrl(url)
        // Only origin-root URLs without userinfo, query or fragment are persisted.
        // Path segments can be opaque access tokens and cannot be classified safely.
        val file = if (cacheable) File(cacheDirectory, sha256(url) + ".webp") else null
        val cached = file?.let { cacheFile ->
            withContext(Dispatchers.IO) {
                if (cacheFile.isFile && UrlPreviewCachePolicy.isFresh(cacheFile.lastModified(), System.currentTimeMillis(), CACHE_TTL_MS)) {
                    BitmapFactory.decodeFile(cacheFile.absolutePath)
                } else {
                    cacheFile.delete()
                    null
                }
            }
        }
        if (cached != null) return cached

        // The deadline includes waiting for the global renderer slot as well as WebView loading.
        return withTimeoutOrNull(12_000L) {
            renderSemaphore.withPermit {
                val secondCheck = file?.let { cacheFile ->
                    withContext(Dispatchers.IO) {
                        if (cacheFile.isFile && UrlPreviewCachePolicy.isFresh(cacheFile.lastModified(), System.currentTimeMillis(), CACHE_TTL_MS)) {
                            BitmapFactory.decodeFile(cacheFile.absolutePath)
                        } else null
                    }
                }
                if (secondCheck != null) return@withPermit secondCheck

                val rendered = render(context, url) ?: return@withPermit null
                val bitmap = rendered.bitmap ?: return@withPermit null
                if (cacheable && rendered.finalUrlIsCacheable) {
                    file?.let { cacheFile ->
                        withContext(Dispatchers.IO) {
                            cacheFile.parentFile?.mkdirs()
                            runCatching {
                                cacheFile.outputStream().use { bitmap.compress(Bitmap.CompressFormat.WEBP, 76, it) }
                                pruneCache(cacheFile.parentFile)
                            }
                        }
                    }
                }
                bitmap
            }
        }
    }

    private data class PreviewRenderResult(val bitmap: Bitmap?, val finalUrlIsCacheable: Boolean)

    private fun isCacheableUrl(value: String): Boolean {
        val uri = runCatching { Uri.parse(value) }.getOrNull() ?: return false
        if (uri.scheme !in setOf("http", "https") || uri.host.isNullOrBlank()) return false
        val hasNonRootPath = uri.encodedPath.orEmpty().trim('/').isNotEmpty()
        return UrlPreviewCachePolicy.isPersistableUrl(
            hasUserInfo = !uri.encodedUserInfo.isNullOrBlank(),
            hasQuery = !uri.encodedQuery.isNullOrBlank(),
            hasFragment = !uri.encodedFragment.isNullOrBlank(),
            hasNonRootPath = hasNonRootPath,
        )
    }

    private fun ensureCachePolicy(directory: File) {
        synchronized(cachePolicyLock) {
            val marker = File(directory, ".policy-version")
            val currentVersion = runCatching { marker.readText() }.getOrNull()
            if (currentVersion != CACHE_POLICY_VERSION) {
                UrlPreviewCachePolicy.clearCache(directory)
                directory.mkdirs()
                marker.writeText(CACHE_POLICY_VERSION)
            } else {
                directory.mkdirs()
            }
        }
    }

    private suspend fun render(context: android.content.Context, url: String): PreviewRenderResult? =
        withContext(Dispatchers.Main.immediate) {
            val activity = context.findActivity() ?: return@withContext null
            val host = activity.window.decorView as? ViewGroup ?: return@withContext null
            suspendCancellableCoroutine<PreviewRenderResult?> { continuation ->
                val webView = WebView(activity)
                val destroyed = AtomicBoolean(false)
                val completed = AtomicBoolean(false)
                fun dispose() {
                    if (destroyed.compareAndSet(false, true)) {
                        runCatching { webView.stopLoading() }
                        runCatching { webView.clearCache(true) }
                        runCatching { webView.clearHistory() }
                        runCatching { (webView.parent as? ViewGroup)?.removeView(webView) }
                        runCatching { webView.destroy() }
                        // LinkPilot currently uses WebView only for previews. CookieManager is
                        // process-wide, so cookies are disabled globally and cleared on teardown.
                        runCatching { CookieManager.getInstance().removeAllCookies(null) }
                    }
                }
                fun finish(bitmap: Bitmap?, finalUrl: String? = null) {
                    if (continuation.isActive && completed.compareAndSet(false, true)) {
                        continuation.resume(
                            if (bitmap == null) null
                            else PreviewRenderResult(bitmap, finalUrl?.let(::isCacheableUrl) == true),
                        )
                    }
                    dispose()
                }
                webView.setBackgroundColor(Color.WHITE)
                webView.setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                webView.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                webView.isVerticalScrollBarEnabled = false
                webView.isHorizontalScrollBarEnabled = false
                CookieManager.getInstance().apply {
                    setAcceptCookie(false)
                    setAcceptThirdPartyCookies(webView, false)
                }
                webView.settings.apply {
                    javaScriptEnabled = false
                    domStorageEnabled = false
                    databaseEnabled = false
                    loadsImagesAutomatically = true
                    blockNetworkImage = false
                    safeBrowsingEnabled = true
                    allowFileAccess = false
                    allowContentAccess = false
                    javaScriptCanOpenWindowsAutomatically = false
                    setSupportMultipleWindows(false)
                    mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    setOffscreenPreRaster(true)
                }
                webView.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        return request.url.scheme !in setOf("http", "https")
                    }

                    override fun onPageFinished(view: WebView, loadedUrl: String) {
                        if (completed.get() || destroyed.get()) return
                        view.postVisualStateCallback(
                            System.nanoTime(),
                            object : WebView.VisualStateCallback() {
                                override fun onComplete(requestId: Long) {
                                    view.postDelayed({
                                        if (!continuation.isActive || destroyed.get() || completed.get()) return@postDelayed
                                        val bitmap = runCatching {
                                            view.measure(
                                                android.view.View.MeasureSpec.makeMeasureSpec(PREVIEW_WIDTH, android.view.View.MeasureSpec.EXACTLY),
                                                android.view.View.MeasureSpec.makeMeasureSpec(PREVIEW_HEIGHT, android.view.View.MeasureSpec.EXACTLY),
                                            )
                                            view.layout(0, 0, PREVIEW_WIDTH, PREVIEW_HEIGHT)
                                            Bitmap.createBitmap(PREVIEW_WIDTH, PREVIEW_HEIGHT, Bitmap.Config.RGB_565).also {
                                                view.draw(Canvas(it))
                                            }
                                        }.getOrNull()
                                        finish(bitmap, view.url ?: loadedUrl)
                                    }, 500L)
                                }
                            },
                        )
                    }

                    override fun onReceivedError(
                        view: WebView,
                        request: WebResourceRequest,
                        error: android.webkit.WebResourceError,
                    ) {
                        if (request.isForMainFrame) finish(null)
                    }

                    override fun onRenderProcessGone(
                        view: WebView,
                        detail: android.webkit.RenderProcessGoneDetail,
                    ): Boolean {
                        finish(null)
                        return true
                    }
                }
                continuation.invokeOnCancellation {
                    webView.post { dispose() }
                }
                // A detached WebView can report page completion without producing a drawable frame.
                // Attach it to the Activity window, positioned outside the visible viewport.
                runCatching {
                    host.addView(
                        webView,
                        FrameLayout.LayoutParams(PREVIEW_WIDTH, PREVIEW_HEIGHT).apply {
                            gravity = Gravity.TOP or Gravity.START
                            leftMargin = -PREVIEW_WIDTH
                            topMargin = -PREVIEW_HEIGHT
                        },
                    )
                    webView.loadUrl(url)
                }.onFailure { finish(null) }
            }
        }

    private fun sha256(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    private fun pruneCache(directory: File?) {
        val files = directory?.listFiles()?.filter { it.isFile && it.extension == "webp" } ?: return
        UrlPreviewCachePolicy.filesToPrune(files, MAX_CACHE_BYTES).forEach(File::delete)
    }
}


private fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}

package xyz.maralex.linkpilot.ui

import xyz.maralex.linkpilot.LocalLocaleStrings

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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import xyz.maralex.linkpilot.R
import xyz.maralex.linkpilot.domain.shorturl.*
import xyz.maralex.linkpilot.ShortUrlDisplaySettings
import xyz.maralex.linkpilot.ShortUrlLayout

@Composable
fun ShortUrlsScreen(viewModel: ShortUrlsViewModel, displaySettings: ShortUrlDisplaySettings) {
    val strings = LocalLocaleStrings.current
    val state by viewModel.state.collectAsState()
    var showCreate by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<ShortUrl?>(null) }
    var deleteTarget by remember { mutableStateOf<ShortUrl?>(null) }
    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(displaySettings.itemsPerPage) { viewModel.setItemsPerPage(displaySettings.itemsPerPage) }

    LazyVerticalGrid(
        columns = if (displaySettings.layout == ShortUrlLayout.LIST) GridCells.Fixed(1) else GridCells.Adaptive(minSize = 320.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    if (maxWidth < 420.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(strings["short_urls.heading"], style = MaterialTheme.typography.headlineSmall)
                                Text("${state.totalItems} ${strings["short_urls.entriesInInstance"]}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(onClick = { showCreate = true }, modifier = Modifier.fillMaxWidth(), enabled = state.profileId != null && !state.saving) {
                                Text(strings["short_urls.create"])
                            }
                        }
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(strings["short_urls.heading"], style = MaterialTheme.typography.headlineSmall)
                                Text("${state.totalItems} ${strings["short_urls.entriesInInstance"]}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(onClick = { showCreate = true }, enabled = state.profileId != null && !state.saving) {
                                Text(strings["short_urls.create"])
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = state.searchTerm,
                    onValueChange = viewModel::search,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(strings["short_urls.search"]) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.large,
                )
                if (state.domain != null || state.tags.isNotEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(strings["short_urls.activeFilters"], style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text(
                                    buildString {
                                        state.domain?.let { append(it) }
                                        if (state.domain != null && state.tags.isNotEmpty()) append(" · ")
                                        if (state.tags.isNotEmpty()) append(state.tags.joinToString())
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            SecondaryActionButton(onClick = {
                                viewModel.filterDomain(null)
                                viewModel.filterTags(emptyList())
                            }) { Text(strings["short_urls.reset"]) }
                        }
                    }
                }
                if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                state.error?.let { error ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    ) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(strings["short_urls.loadFailed"], style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                            Text(
                                when (error) {
                                    "NO_ACTIVE_PROFILE" -> strings["short_urls.noProfileError"]
                                    "DETAIL_FAILED" -> strings["short_urls.detailError"]
                                    "DELETE_FAILED" -> strings["short_urls.deleteError"]
                                    "SAVE_FAILED" -> strings["short_urls.saveError"]
                                    "AUTH_FAILED" -> strings["short_urls.authError"]
                                    "PERMISSION_DENIED" -> strings["short_urls.permissionError"]
                                    "RESOURCE_NOT_FOUND" -> strings["short_urls.notFoundError"]
                                    "CONFLICT" -> strings["short_urls.conflictError"]
                                    "OPERATION_REJECTED" -> strings["short_urls.rejectedError"]
                                    "RATE_LIMITED" -> strings["short_urls.rateLimitError"]
                                    "SERVER_ERROR" -> strings["short_urls.serverError"]
                                    "VALIDATION_FAILED" -> strings["short_urls.validationError"]
                                    else -> strings["short_urls.genericLoadError"]
                                },
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            OutlinedButton(onClick = { viewModel.load(state.page) }) { Text(strings["common.retry"]) }
                        }
                    }
                }
            }
        }

        if (state.loading && state.items.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(22.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(strings["short_urls.loading"], style = MaterialTheme.typography.titleMedium)
                            Text(strings["short_urls.loadingDescription"], color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        if (!state.loading && state.items.isEmpty() && state.error == null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings["short_urls.emptyTitle"], style = MaterialTheme.typography.titleMedium)
                        Text(
                            strings["short_urls.emptyDescription"],
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(onClick = { showCreate = true }, enabled = state.profileId != null) {
                            Text(strings["short_urls.create"])
                        }
                    }
                }
            }
        }

        items(state.items, key = { it.shortCode + (it.domain ?: "") }) { item ->
            if (displaySettings.layout == ShortUrlLayout.LIST) {
                ShortUrlListItem(item) { viewModel.open(item) }
            } else {
                ShortUrlCard(item, showPreview = displaySettings.previewsEnabled) { viewModel.open(item) }
            }
        }

        if (state.items.isNotEmpty() && state.pagesCount > 1) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    Text(
                        strings["short_urls.page"].replace("{page}", state.page.toString()).replace("{pages}", maxOf(state.pagesCount, 1).toString()).replace("{total}", state.totalItems.toString()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row {
                        SecondaryActionButton(onClick = { viewModel.load(state.page - 1) }, enabled = state.page > 1 && !state.loading) {
                            Text(strings["short_urls.previous"])
                        }
                        SecondaryActionButton(onClick = { viewModel.load(state.page + 1) }, enabled = state.page < state.pagesCount && !state.loading) {
                            Text(strings["short_urls.nextPage"])
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        ShortUrlEditorDialog(
            title = strings["short_urls.create"],
            domains = state.availableDomains.map { it.domain },
            tags = state.availableTags,
            saving = state.saving,
            onDismiss = { showCreate = false },
            onSave = { viewModel.create(it); showCreate = false },
        )
    }
    state.selected?.let { selected ->
        LinkPilotAlertDialog(
            onDismissRequest = viewModel::closeDetails,
            title = { Text(selected.title ?: selected.shortCode) },
            text = {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 540.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    LinkPilotCard(
                        contentPadding = 16.dp,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            strings["short_urls.shortLinkLabel"],
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        SelectionContainer {
                            Text(
                                selected.shortUrl,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Text(
                            strings["short_urls.slugReadonly"],
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    LinkPilotCard(contentPadding = 16.dp, containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                        Text(strings["short_urls.destinationQuestion"], style = MaterialTheme.typography.titleSmall)
                        SelectionContainer {
                            Text(
                                selected.longUrl,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        selected.domain?.let {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                strings["short_urls.domainInfo"].replace("{domain}", it),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    LinkPilotCard(contentPadding = 16.dp, containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                        Text(
                            strings["short_urls.visitsLabel"],
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            selected.totalVisits.toString(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    LinkPilotCard(contentPadding = 16.dp, containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                        Text(strings["short_urls.metadataHeading"], style = MaterialTheme.typography.titleSmall)
                        Text(
                            strings["short_urls.tagsInfo"].replace("{tags}", selected.tags.joinToString().ifBlank { "—" }),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        selected.validSince?.let {
                            Text(strings["short_urls.validSince"].replace("{date}", it), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        selected.validUntil?.let {
                            Text(strings["short_urls.validUntil"].replace("{date}", it), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        selected.maxVisits?.let {
                            Text(strings["short_urls.maxVisits"].replace("{count}", it.toString()), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            strings["short_urls.created"].replace("{date}", selected.dateCreated),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            confirmButton = {
                SecondaryActionButton(onClick = { editTarget = selected; viewModel.closeDetails() }) {
                    Text(strings["short_urls.edit"])
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DestructiveActionButton(onClick = { deleteTarget = selected }) { Text(strings["short_urls.delete"]) }
                    SecondaryActionButton(onClick = viewModel::closeDetails) { Text(strings["common.cancel"]) }
                }
            },
        )
    }
    editTarget?.let { selected ->
        ShortUrlEditorDialog(
            title = strings["short_urls.edit"],
            initial = selected,
            domains = emptyList(),
            tags = state.availableTags,
            saving = state.saving,
            onDismiss = { editTarget = null },
            onSave = { draft ->
                viewModel.update(
                    selected.shortCode,
                    selected.domain,
                    ShortUrlUpdate(longUrl = draft.longUrl, title = draft.title, tags = draft.tags),
                )
                editTarget = null
            },
        )
    }
    deleteTarget?.let { selected ->
        LinkPilotAlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(strings["short_urls.delete"]) },
            text = { Text(strings["short_urls.confirmDelete"].replace("{url}", selected.shortUrl)) },
            confirmButton = {
                DestructiveActionButton(onClick = { viewModel.delete(selected); deleteTarget = null }) {
                    Text(strings["short_urls.delete"], color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { SecondaryActionButton(onClick = { deleteTarget = null }) { Text(strings["common.cancel"]) } },
        )
    }
}

@Composable
private fun ShortUrlListItem(item: ShortUrl, onClick: () -> Unit) {
    val strings = LocalLocaleStrings.current
    LinkPilotCard(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        contentPadding = 16.dp,
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Text(item.title ?: item.shortCode, style = MaterialTheme.typography.titleMedium)
        Text(item.shortUrl, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        Text(item.longUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(strings["short_urls.visits"].replace("{count}", item.totalVisits.toString()), style = MaterialTheme.typography.labelMedium)
            TextButton(onClick = onClick) { Text(strings["short_urls.showDetails"]) }
        }
    }
}

@Composable
private fun ShortUrlCard(item: ShortUrl, showPreview: Boolean, onClick: () -> Unit) {
    val strings = LocalLocaleStrings.current
    LinkPilotCard(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        contentPadding = 18.dp,
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(item.title ?: item.shortCode, style = MaterialTheme.typography.titleLarge)
                    Text(item.shortUrl, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
                if (showPreview) UrlPreview(item.longUrl)
            }
            Text(item.longUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(strings["short_urls.visits"].replace("{count}", item.totalVisits.toString()), style = MaterialTheme.typography.labelMedium)
                SecondaryActionButton(onClick = onClick) { Text(strings["short_urls.showDetails"]) }
            }
            if (item.tags.isNotEmpty()) {
                Text(item.tags.joinToString("  ·  "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

@Composable
private fun UrlPreview(url: String) {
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
private object UrlPreviewCache {
    private const val PREVIEW_WIDTH = 480
    private const val PREVIEW_HEIGHT = 300
    private const val CACHE_TTL_MS = 7L * 24 * 60 * 60 * 1000
    private const val MAX_CACHE_BYTES = 40L * 1024 * 1024
    private val renderSemaphore = Semaphore(1)

    suspend fun load(context: android.content.Context, url: String): Bitmap? {
        val parsed = runCatching { Uri.parse(url) }.getOrNull() ?: return null
        if (parsed.scheme !in setOf("http", "https") || parsed.host.isNullOrBlank()) return null
        val cacheable = UrlPreviewCachePolicy.isPersistableUrl(
            hasUserInfo = !parsed.encodedUserInfo.isNullOrBlank(),
            hasQuery = !parsed.encodedQuery.isNullOrBlank(),
            hasFragment = !parsed.encodedFragment.isNullOrBlank(),
        )
        // URLs carrying common credential/token components are rendered without
        // persisting their snapshots to disk.
        val file = if (cacheable) {
            File(File(context.cacheDir, "url-previews"), sha256(url) + ".webp")
        } else {
            null
        }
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

                val bitmap = render(context, url) ?: return@withPermit null
                file?.let { cacheFile ->
                    withContext(Dispatchers.IO) {
                        cacheFile.parentFile?.mkdirs()
                        runCatching {
                            cacheFile.outputStream().use { bitmap.compress(Bitmap.CompressFormat.WEBP, 76, it) }
                            pruneCache(cacheFile.parentFile)
                        }
                    }
                }
                bitmap
            }
        }
    }

    private suspend fun render(context: android.content.Context, url: String): Bitmap? =
        withContext(Dispatchers.Main.immediate) {
            val activity = context.findActivity() ?: return@withContext null
            val host = activity.window.decorView as? ViewGroup ?: return@withContext null
            suspendCancellableCoroutine { continuation ->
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
                fun finish(bitmap: Bitmap?) {
                    if (continuation.isActive && completed.compareAndSet(false, true)) {
                        continuation.resume(bitmap)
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
                                        finish(bitmap)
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
        val files = directory?.listFiles()?.filter { it.isFile } ?: return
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

@Composable
private fun ShortUrlEditorDialog(
    title: String, domains: List<String>, tags: List<String>, saving: Boolean,
    initial: ShortUrl? = null, onDismiss: () -> Unit, onSave: (ShortUrlDraft) -> Unit,
) {
    val strings = LocalLocaleStrings.current
    var step by remember(initial) { mutableIntStateOf(0) }
    var longUrl by remember(initial) { mutableStateOf(initial?.longUrl.orEmpty()) }
    var customSlug by remember(initial) { mutableStateOf("") }
    var selectedDomain by remember(initial) { mutableStateOf(initial?.domain.orEmpty()) }
    var itemTitle by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var selectedTags by remember(initial) { mutableStateOf(initial?.tags.orEmpty()) }
    var newTag by remember(initial) { mutableStateOf("") }
    val creating = initial == null
    val validUrl = runCatching { Uri.parse(longUrl.trim()).let { it.scheme in setOf("http", "https") && !it.host.isNullOrBlank() } }.getOrDefault(false)
    LinkPilotAlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title)
                if (creating) {
                    Text(listOf(strings["short_urls.stepTarget"], strings["short_urls.stepAssignment"], strings["short_urls.stepReview"])[step], style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    LinearProgressIndicator(progress = (step + 1) / 3f, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        text = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = MaterialTheme.shapes.large,
            ) {
            Column(Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()).padding(4.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (step) {
                    0 -> {
                        Text(strings["short_urls.destinationQuestion"], style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(longUrl, { longUrl = it }, Modifier.fillMaxWidth(), label = { Text(strings["short_urls.longUrl"]) }, placeholder = { Text("https://example.com/my-page") }, singleLine = true, isError = longUrl.isNotBlank() && !validUrl)
                        if (longUrl.isNotBlank() && !validUrl) Text(strings["short_urls.invalidUrl"], color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        if (creating) OutlinedTextField(customSlug, { customSlug = it }, Modifier.fillMaxWidth(), label = { Text(strings["short_urls.customSlug"]) }, singleLine = true)
                    }
                    1 -> {
                        Text(strings["short_urls.domainTags"], style = MaterialTheme.typography.titleMedium)
                        if (creating && domains.isNotEmpty()) {
                            domains.forEach { domain ->
                                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    RadioButton(selected = selectedDomain == domain, onClick = { selectedDomain = domain })
                                    Text(domain)
                                }
                            }
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                RadioButton(selected = selectedDomain.isBlank(), onClick = { selectedDomain = "" })
                                Text(strings["short_urls.defaultDomainChoice"])
                            }
                        }
                        OutlinedTextField(itemTitle, { itemTitle = it }, Modifier.fillMaxWidth(), label = { Text(strings["short_urls.titleField"]) }, singleLine = true)
                        OutlinedTextField(newTag, { newTag = it }, Modifier.fillMaxWidth(), label = { Text(strings["short_urls.newTag"]) }, singleLine = true)
                        SecondaryActionButton(onClick = {
                            val value = newTag.trim()
                            if (value.isNotEmpty() && selectedTags.none { it.equals(value, true) }) selectedTags = selectedTags + value
                            newTag = ""
                        }, enabled = newTag.isNotBlank()) { Text(strings["short_urls.addTag"]) }
                        tags.forEach { tag ->
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Checkbox(checked = tag in selectedTags, onCheckedChange = { checked -> selectedTags = if (checked) selectedTags + tag else selectedTags - tag })
                                Text(tag)
                            }
                        }
                    }
                    else -> {
                        Text(strings["short_urls.reviewDetails"], style = MaterialTheme.typography.titleMedium)
                        Text(strings["short_urls.target"], style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(longUrl)
                        if (creating) {
                            Text(strings["short_urls.slug"], style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(customSlug.ifBlank { strings["short_urls.generated"] })
                            Text(strings["short_urls.domainLabel"], style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(selectedDomain.ifBlank { strings["short_urls.defaultDomain"] })
                        }
                        Text(strings["short_urls.titlePrefix"] + itemTitle.ifBlank { strings["short_urls.noTitle"] })
                        Text(strings["short_urls.tagsPrefix"] + selectedTags.joinToString().ifBlank { strings["short_urls.noTags"] })
                    }
                }
            }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (creating && step > 0) SecondaryActionButton(onClick = { step-- }, enabled = !saving) { Text(strings["short_urls.back"]) }
                Button(onClick = {
                    if (creating && step < 2) step++
                    else onSave(ShortUrlDraft(longUrl.trim(), customSlug.takeIf { creating && it.isNotBlank() }, selectedDomain.takeIf { creating && it.isNotBlank() }, itemTitle.takeIf { it.isNotBlank() }, selectedTags))
                }, enabled = !saving && validUrl) {
                    Text(if (saving) strings["short_urls.saving"] else if (creating && step < 2) strings["short_urls.next"] else if (creating) strings["short_urls.create"] else strings["short_urls.saveChanges"])
                }
            }
        },
        dismissButton = { SecondaryActionButton(onClick = onDismiss, enabled = !saving) { Text(strings["common.cancel"]) } },
    )
}

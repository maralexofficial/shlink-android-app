package xyz.maralex.linkpilot.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import xyz.maralex.linkpilot.R
import xyz.maralex.linkpilot.domain.shorturl.*

@Composable
fun ShortUrlsScreen(viewModel: ShortUrlsViewModel) {
    val state by viewModel.state.collectAsState()
    var showCreate by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<ShortUrl?>(null) }
    var deleteTarget by remember { mutableStateOf<ShortUrl?>(null) }
    LaunchedEffect(Unit) { viewModel.load() }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 320.dp),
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
                                Text("Deine Kurzlinks", style = MaterialTheme.typography.headlineSmall)
                                Text("${state.totalItems} Einträge in dieser Instanz", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(onClick = { showCreate = true }, modifier = Modifier.fillMaxWidth(), enabled = state.profileId != null && !state.saving) {
                                Text(stringResource(R.string.short_urls_create))
                            }
                        }
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("Deine Kurzlinks", style = MaterialTheme.typography.headlineSmall)
                                Text("${state.totalItems} Einträge in dieser Instanz", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(onClick = { showCreate = true }, enabled = state.profileId != null && !state.saving) {
                                Text(stringResource(R.string.short_urls_create))
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = state.searchTerm,
                    onValueChange = viewModel::search,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(stringResource(R.string.short_urls_search)) },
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
                                Text("Aktive Filter", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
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
                            }) { Text("Zurücksetzen") }
                        }
                    }
                }
                if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                state.error?.let {
                    StatusBanner(
                        message = when (it) {
                                "NO_ACTIVE_PROFILE" -> stringResource(R.string.short_urls_no_profile)
                                "DETAIL_FAILED" -> stringResource(R.string.short_urls_detail_error)
                                "DELETE_FAILED" -> stringResource(R.string.short_urls_delete_error)
                                "SAVE_FAILED" -> stringResource(R.string.short_urls_save_error)
                                "AUTH_FAILED" -> stringResource(R.string.short_urls_auth_error)
                                "PERMISSION_DENIED" -> stringResource(R.string.short_urls_permission_error)
                                "RESOURCE_NOT_FOUND" -> stringResource(R.string.short_urls_not_found_error)
                                "CONFLICT" -> stringResource(R.string.short_urls_conflict_error)
                                "OPERATION_REJECTED" -> stringResource(R.string.short_urls_rejected_error)
                                "RATE_LIMITED" -> stringResource(R.string.short_urls_rate_limit_error)
                                "SERVER_ERROR" -> stringResource(R.string.short_urls_server_error)
                                "VALIDATION_FAILED" -> stringResource(R.string.short_urls_validation_error)
                                else -> stringResource(R.string.short_urls_load_error)
                            },
                        success = false,
                    )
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
                        Text("Hier ist noch Platz für deinen nächsten Kurzlink.", style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.short_urls_empty),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(onClick = { showCreate = true }, enabled = state.profileId != null) {
                            Text(stringResource(R.string.short_urls_create))
                        }
                    }
                }
            }
        }

        items(state.items, key = { it.shortCode + (it.domain ?: "") }) { item ->
            ShortUrlCard(item) { viewModel.open(item) }
        }

        if (state.items.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.short_urls_page, state.page, maxOf(state.pagesCount, 1), state.totalItems),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row {
                        SecondaryActionButton(onClick = { viewModel.load(state.page - 1) }, enabled = state.page > 1 && !state.loading) {
                            Text(stringResource(R.string.short_urls_previous))
                        }
                        SecondaryActionButton(onClick = { viewModel.load(state.page + 1) }, enabled = state.page < state.pagesCount && !state.loading) {
                            Text(stringResource(R.string.short_urls_next))
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        ShortUrlEditorDialog(
            title = stringResource(R.string.short_urls_create),
            domains = state.availableDomains.map { it.domain },
            tags = state.availableTags,
            saving = state.saving,
            onDismiss = { showCreate = false },
            onSave = { viewModel.create(it); showCreate = false },
        )
    }
    state.selected?.let { selected ->
        AlertDialog(
            onDismissRequest = viewModel::closeDetails,
            title = { Text(selected.title ?: selected.shortCode) },
            text = {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(selected.shortUrl, color = MaterialTheme.colorScheme.primary)
                    Text(selected.longUrl, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    selected.domain?.let { Text(stringResource(R.string.short_urls_domain, it)) }
                    Text(stringResource(R.string.short_urls_visits, selected.totalVisits))
                    selected.validSince?.let { Text(stringResource(R.string.short_urls_valid_since, it)) }
                    selected.validUntil?.let { Text(stringResource(R.string.short_urls_valid_until, it)) }
                    selected.maxVisits?.let { Text(stringResource(R.string.short_urls_max_visits, it)) }
                    Text(stringResource(R.string.short_urls_slug_readonly), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(stringResource(R.string.short_urls_tags, selected.tags.joinToString().ifBlank { "—" }))
                    Text(stringResource(R.string.short_urls_created, selected.dateCreated), style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                SecondaryActionButton(onClick = { editTarget = selected; viewModel.closeDetails() }) {
                    Text(stringResource(R.string.short_urls_edit))
                }
            },
            dismissButton = {
                Row {
                    DestructiveActionButton(onClick = { deleteTarget = selected }) { Text(stringResource(R.string.short_urls_delete)) }
                    SecondaryActionButton(onClick = viewModel::closeDetails) { Text(stringResource(R.string.cancel_edit)) }
                }
            },
        )
    }
    editTarget?.let { selected ->
        ShortUrlEditorDialog(
            title = stringResource(R.string.short_urls_edit),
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
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringResource(R.string.short_urls_delete)) },
            text = { Text(stringResource(R.string.short_urls_confirm_delete, selected.shortUrl)) },
            confirmButton = {
                DestructiveActionButton(onClick = { viewModel.delete(selected); deleteTarget = null }) {
                    Text(stringResource(R.string.short_urls_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { SecondaryActionButton(onClick = { deleteTarget = null }) { Text(stringResource(R.string.cancel_edit)) } },
        )
    }
}

@Composable
private fun ShortUrlCard(item: ShortUrl, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(item.title ?: item.shortCode, style = MaterialTheme.typography.titleLarge)
                    Text(item.shortUrl, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
                UrlPreview(item.longUrl)
            }
            Text(item.longUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.short_urls_visits, item.totalVisits), style = MaterialTheme.typography.labelMedium)
                SecondaryActionButton(onClick = onClick) { Text("Details anzeigen  →") }
            }
            if (item.tags.isNotEmpty()) {
                Text(item.tags.joinToString("  ·  "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

@Composable
private fun UrlPreview(url: String) {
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
            .semantics { contentDescription = "Zielseite öffnen" },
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
            else -> Text("WEB", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private data class UrlPreviewState(
    val bitmap: Bitmap? = null,
    val loading: Boolean,
)

/**
 * Generates small, JavaScript-disabled WebView snapshots on demand.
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
        val file = File(File(context.cacheDir, "url-previews"), sha256(url) + ".webp")
        val cached = withContext(Dispatchers.IO) {
            if (file.isFile && System.currentTimeMillis() - file.lastModified() < CACHE_TTL_MS) {
                BitmapFactory.decodeFile(file.absolutePath)
            } else {
                file.delete()
                null
            }
        }
        if (cached != null) return cached

        return renderSemaphore.withPermit {
            val secondCheck = withContext(Dispatchers.IO) {
                if (file.isFile && System.currentTimeMillis() - file.lastModified() < CACHE_TTL_MS) {
                    BitmapFactory.decodeFile(file.absolutePath)
                } else null
            }
            if (secondCheck != null) return@withPermit secondCheck

            val bitmap = withTimeoutOrNull(12_000L) { render(context, url) } ?: return@withPermit null
            withContext(Dispatchers.IO) {
                file.parentFile?.mkdirs()
                runCatching {
                    file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.WEBP, 76, it) }
                    pruneCache(file.parentFile)
                }
            }
            bitmap
        }
    }

    private suspend fun render(context: android.content.Context, url: String): Bitmap? =
        withContext(Dispatchers.Main.immediate) {
            suspendCancellableCoroutine { continuation ->
                val webView = WebView(context)
                val destroyed = AtomicBoolean(false)
                fun dispose() {
                    if (destroyed.compareAndSet(false, true)) {
                        runCatching { webView.stopLoading() }
                        runCatching { webView.destroy() }
                    }
                }
                webView.setBackgroundColor(Color.WHITE)
                webView.settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    safeBrowsingEnabled = true
                    allowFileAccess = false
                    allowContentAccess = false
                    javaScriptCanOpenWindowsAutomatically = false
                    setSupportMultipleWindows(false)
                    mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                }
                webView.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        return request.url.scheme !in setOf("http", "https")
                    }

                    override fun onPageFinished(view: WebView, loadedUrl: String) {
                        view.postDelayed({
                            if (!continuation.isActive || destroyed.get()) return@postDelayed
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
                            if (continuation.isActive) continuation.resume(bitmap)
                            dispose()
                        }, 650L)
                    }
                }
                continuation.invokeOnCancellation {
                    webView.post { dispose() }
                }
                runCatching { webView.loadUrl(url) }.onFailure {
                    if (continuation.isActive) continuation.resume(null)
                    dispose()
                }
            }
        }

    private fun sha256(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    private fun pruneCache(directory: File?) {
        val files = directory?.listFiles()?.filter { it.isFile }?.sortedBy { it.lastModified() } ?: return
        var total = files.sumOf { it.length() }
        for (entry in files) {
            if (total <= MAX_CACHE_BYTES) break
            total -= entry.length()
            entry.delete()
        }
    }
}

@Composable
private fun ShortUrlEditorDialog(
    title: String,
    domains: List<String>,
    tags: List<String>,
    saving: Boolean,
    initial: ShortUrl? = null,
    onDismiss: () -> Unit,
    onSave: (ShortUrlDraft) -> Unit,
) {
    var step by remember(initial) { mutableIntStateOf(0) }
    var longUrl by remember(initial) { mutableStateOf(initial?.longUrl.orEmpty()) }
    var customSlug by remember(initial) { mutableStateOf("") }
    var selectedDomain by remember(initial) { mutableStateOf(initial?.domain.orEmpty()) }
    var itemTitle by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var selectedTags by remember(initial) { mutableStateOf(initial?.tags.orEmpty()) }
    var newTag by remember(initial) { mutableStateOf("") }
    val creating = initial == null
    val canContinue = when (step) {
        0 -> runCatching { Uri.parse(longUrl.trim()).let { it.scheme in setOf("http", "https") && !it.host.isNullOrBlank() } }.getOrDefault(false)
        else -> true
    }
    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(title)
                if (creating) {
                    Text(
                        when (step) {
                            0 -> "Schritt 1 von 3 · Ziel"
                            1 -> "Schritt 2 von 3 · Zuordnung"
                            else -> "Schritt 3 von 3 · Prüfen & erstellen"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    LinearProgressIndicator(
                        progress = { (step + 1) / 3f },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (step) {
                    0 -> {
                        Text("Wohin soll dein Kurzlink weiterleiten?", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = longUrl,
                            onValueChange = { longUrl = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.short_urls_long_url)) },
                            placeholder = { Text("https://example.com/meine-seite") },
                            singleLine = true,
                            isError = longUrl.isNotBlank() && !canContinue,
                        )
                        if (longUrl.isNotBlank() && !canContinue) {
                            Text("Bitte eine gültige HTTP- oder HTTPS-Zieladresse eingeben.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                        if (creating) {
                            OutlinedTextField(
                                value = customSlug,
                                onValueChange = { customSlug = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(stringResource(R.string.short_urls_custom_slug)) },
                                singleLine = true,
                            )
                        }
                    }
                    1 -> {
                        Text("Lege fest, wie dein Kurzlink organisiert wird.", style = MaterialTheme.typography.titleMedium)
                        if (creating && domains.isNotEmpty()) {
                            Text("Domain", style = MaterialTheme.typography.labelLarge)
                            domains.forEach { domain ->
                                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    RadioButton(
                                        selected = selectedDomain == domain,
                                        onClick = { selectedDomain = domain },
                                    )
                                    Text(domain)
                                }
                            }
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                RadioButton(selected = selectedDomain.isBlank(), onClick = { selectedDomain = "" })
                                Text(stringResource(R.string.short_urls_default_domain))
                            }
                        }
                        OutlinedTextField(
                            value = itemTitle,
                            onValueChange = { itemTitle = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.short_urls_title_field)) },
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = newTag,
                            onValueChange = { newTag = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Neuen Tag hinzufügen") },
                            singleLine = true,
                        )
                        SecondaryActionButton(
                            onClick = {
                                val value = newTag.trim()
                                if (value.isNotEmpty() && selectedTags.none { it.equals(value, ignoreCase = true) }) {
                                    selectedTags = selectedTags + value
                                }
                                newTag = ""
                            },
                            enabled = newTag.isNotBlank(),
                        ) { Text("Tag übernehmen") }
                        tags.forEach { tag ->
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Checkbox(
                                    checked = tag in selectedTags,
                                    onCheckedChange = { checked ->
                                        selectedTags = if (checked) selectedTags + tag else selectedTags - tag
                                    },
                                )
                                Text(tag)
                            }
                        }
                        if (selectedTags.isNotEmpty()) {
                            Text("Ausgewählt: " + selectedTags.joinToString(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    else -> {
                        Text("Bitte prüfe deine Angaben vor dem Erstellen.", style = MaterialTheme.typography.titleMedium)
                        Text("Zieladresse", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(longUrl.trim(), style = MaterialTheme.typography.bodyMedium)
                        if (creating) {
                            Text("Kurzcode", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(customSlug.ifBlank { "Automatisch durch Shlink" })
                            Text("Domain", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(selectedDomain.ifBlank { "Standard-Domain" })
                        }
                        Text("Titel", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(itemTitle.ifBlank { "Kein Titel" })
                        Text("Tags", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(selectedTags.joinToString().ifBlank { "Keine Tags" })
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (creating && step > 0) {
                    SecondaryActionButton(onClick = { step-- }, enabled = !saving) { Text("Zurück") }
                }
                Button(
                    onClick = {
                        if (creating && step < 2) {
                            step++
                        } else if (longUrl.isNotBlank() && canContinue) {
                            onSave(
                                ShortUrlDraft(
                                    longUrl = longUrl.trim(),
                                    customSlug = customSlug.takeIf { creating && it.isNotBlank() },
                                    domain = selectedDomain.takeIf { creating && it.isNotBlank() },
                                    title = itemTitle.takeIf { it.isNotBlank() },
                                    tags = selectedTags,
                                ),
                            )
                        }
                    },
                    enabled = !saving && canContinue && longUrl.isNotBlank(),
                ) {
                    Text(
                        when {
                            saving -> "Speichert …"
                            creating && step < 2 -> "Weiter"
                            creating -> "Short URL erstellen"
                            else -> "Änderungen speichern"
                        },
                    )
                }
            }
        },
        dismissButton = {
            SecondaryActionButton(onClick = onDismiss, enabled = !saving) {
                Text(stringResource(R.string.cancel_edit))
            }
        },
    )
}

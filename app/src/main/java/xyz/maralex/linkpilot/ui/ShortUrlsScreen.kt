package xyz.maralex.linkpilot.ui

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
                            TextButton(onClick = {
                                viewModel.filterDomain(null)
                                viewModel.filterTags(emptyList())
                            }) { Text("Zurücksetzen") }
                        }
                    }
                }
                if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                state.error?.let {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Text(
                            when (it) {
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
                            Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.error,
                        )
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
                        TextButton(onClick = { viewModel.load(state.page - 1) }, enabled = state.page > 1 && !state.loading) {
                            Text(stringResource(R.string.short_urls_previous))
                        }
                        TextButton(onClick = { viewModel.load(state.page + 1) }, enabled = state.page < state.pagesCount && !state.loading) {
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
                TextButton(onClick = { editTarget = selected; viewModel.closeDetails() }) {
                    Text(stringResource(R.string.short_urls_edit))
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { deleteTarget = selected }) { Text(stringResource(R.string.short_urls_delete), color = MaterialTheme.colorScheme.error) }
                    TextButton(onClick = viewModel::closeDetails) { Text(stringResource(R.string.cancel_edit)) }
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
                TextButton(onClick = { viewModel.delete(selected); deleteTarget = null }) {
                    Text(stringResource(R.string.short_urls_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text(stringResource(R.string.cancel_edit)) } },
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
            Text(item.title ?: item.shortCode, style = MaterialTheme.typography.titleLarge)
            Text(item.shortUrl, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            Text(item.longUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.short_urls_visits, item.totalVisits), style = MaterialTheme.typography.labelMedium)
                Text("Details anzeigen  →", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
            }
            if (item.tags.isNotEmpty()) {
                Text(item.tags.joinToString("  ·  "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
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
    var longUrl by remember(initial) { mutableStateOf(initial?.longUrl.orEmpty()) }
    var customSlug by remember(initial) { mutableStateOf("") }
    var selectedDomain by remember(initial) { mutableStateOf(initial?.domain.orEmpty()) }
    var itemTitle by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var selectedTags by remember(initial) { mutableStateOf(initial?.tags.orEmpty()) }
    var newTag by remember(initial) { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(longUrl, { longUrl = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.short_urls_long_url)) }, singleLine = true)
                if (initial == null) {
                    OutlinedTextField(customSlug, { customSlug = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.short_urls_custom_slug)) }, singleLine = true)
                    if (domains.isNotEmpty()) {
                        var expanded by remember { mutableStateOf(false) }
                        Box {
                            OutlinedButton(onClick = { expanded = true }) {
                                Text(selectedDomain.ifBlank { stringResource(R.string.short_urls_default_domain) })
                            }
                            DropdownMenu(expanded, { expanded = false }) {
                                domains.forEach { domain ->
                                    DropdownMenuItem(text = { Text(domain) }, onClick = { selectedDomain = domain; expanded = false })
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(itemTitle, { itemTitle = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.short_urls_title_field)) }, singleLine = true)
                Text(stringResource(R.string.short_urls_tags, selectedTags.joinToString().ifBlank { "—" }))
                OutlinedTextField(newTag, { newTag = it }, Modifier.fillMaxWidth(), label = { Text("Neuen Tag hinzufügen") }, singleLine = true)
                TextButton(
                    onClick = {
                        val value = newTag.trim()
                        if (value.isNotEmpty() && selectedTags.none { it.equals(value, ignoreCase = true) }) selectedTags = selectedTags + value
                        newTag = ""
                    },
                    enabled = newTag.isNotBlank(),
                ) { Text("Tag übernehmen") }
                tags.forEach { tag ->
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Checkbox(checked = tag in selectedTags, onCheckedChange = {
                            selectedTags = if (it) selectedTags + tag else selectedTags - tag
                        })
                        Text(tag)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (longUrl.isNotBlank()) onSave(
                        ShortUrlDraft(
                            longUrl = longUrl.trim(),
                            customSlug = customSlug.takeIf { initial == null && it.isNotBlank() },
                            domain = selectedDomain.takeIf { initial == null && it.isNotBlank() },
                            title = itemTitle.takeIf { it.isNotBlank() },
                            tags = selectedTags,
                        ),
                    )
                },
                enabled = !saving && longUrl.isNotBlank(),
            ) { Text(if (saving) "Speichert …" else "Short URL speichern") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !saving) { Text(stringResource(R.string.cancel_edit)) } },
    )
}

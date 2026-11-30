package xyz.maralex.linkpilot.ui

import xyz.maralex.linkpilot.LocalLocaleStrings
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.material3.CircularProgressIndicator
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

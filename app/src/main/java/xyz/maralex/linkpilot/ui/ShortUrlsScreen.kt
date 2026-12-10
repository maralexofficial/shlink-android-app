package xyz.maralex.linkpilot.ui

import xyz.maralex.linkpilot.LocalLocaleStrings
import xyz.maralex.linkpilot.LocaleStrings
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import xyz.maralex.linkpilot.domain.shorturl.*
import xyz.maralex.linkpilot.ShortUrlDisplaySettings
import xyz.maralex.linkpilot.ShortUrlLayout

// Phase 1 changes (see NOTES.md):
// - The detail LinkPilotAlertDialog (state.selected block) is gone: tapping a
//   card/list item now navigates via onOpenDetail to the full-screen
//   ShortUrlDetailScreen instead of opening a dialog over the list.
// - Deletion moved to the detail screen: deleteTarget and its dialog are
//   removed here. The detail screen calls back into the shell, which wires
//   onDelete to viewModel.delete + navigate back.
// - The edit dialog stays here. An edit requested from the detail screen
//   arrives as editRequest (set by the shell) and opens the same dialog.
// - viewModel.open()/closeDetails() and state.selected are no longer used by
//   this screen; the ViewModel itself is untouched (see NOTES.md).
// - Feedback for list actions is owned by the shell: copy feedback comes
//   via onCopyShortUrl, create/update/delete feedback via the ViewModel's
//   feedbackEvents (Phase 2).
// - sortLabel is declared before the composable that uses it: a local fun
//   called before its declaration broke CI once ("unresolved reference"),
//   so every helper used below is declared up here.
/** Locale label for a sort order; shared by the sort button and the sort dialog. */
private fun sortLabel(sort: ShortUrlSort, strings: LocaleStrings): String = when (sort) {
    ShortUrlSort.NEWEST -> strings["short_urls.sortNewest"]
    ShortUrlSort.OLDEST -> strings["short_urls.sortOldest"]
    ShortUrlSort.MOST_VISITED -> strings["short_urls.sortMostVisited"]
    ShortUrlSort.LEAST_VISITED -> strings["short_urls.sortLeastVisited"]
    ShortUrlSort.SHORT_CODE_ASC -> strings["short_urls.sortShortCodeAsc"]
    ShortUrlSort.SHORT_CODE_DESC -> strings["short_urls.sortShortCodeDesc"]
}

@Composable
fun ShortUrlsScreen(
    viewModel: ShortUrlsViewModel,
    displaySettings: ShortUrlDisplaySettings,
    onOpenDetail: (ShortUrl) -> Unit = {},
    editRequest: ShortUrl? = null,
    onEditRequestConsumed: () -> Unit = {},
    // Merged (Phase 3): copy handler for the card/list copy button. The
    // shell owns the clipboard write plus feedback; the default keeps
    // existing call sites compiling.
    onCopyShortUrl: (String) -> Unit = {},
) {
    val strings = LocalLocaleStrings.current
    val state by viewModel.state.collectAsState()
    var showCreate by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<ShortUrl?>(null) }
    var showSortDialog by remember { mutableStateOf(false) }
    var showFilterDialog by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(displaySettings.itemsPerPage) { viewModel.setItemsPerPage(displaySettings.itemsPerPage) }
    // Phase 1: an edit requested from the detail screen opens the editor
    // dialog here once the navigation has popped back to the list.
    LaunchedEffect(editRequest) {
        if (editRequest != null) {
            editTarget = editRequest
            onEditRequestConsumed()
        }
    }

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
                // Sort and filter sit under the search field: sorting is
                // server-side (ShortUrlQuery.orderBy), the filter dialog
                // reuses the ViewModel's domain/tag filters, also server-side.
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryActionButton(onClick = { showSortDialog = true }, modifier = Modifier.weight(1f)) {
                        Text(sortLabel(state.sortOrder, strings))
                    }
                    SecondaryActionButton(onClick = { showFilterDialog = true }, modifier = Modifier.weight(1f)) {
                        val activeFilterCount = (if (state.domain != null) 1 else 0) + state.tags.size
                        Text(
                            if (activeFilterCount > 0) "${strings["short_urls.filter"]} ($activeFilterCount)"
                            else strings["short_urls.filter"],
                        )
                    }
                }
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
                        if (state.hasActiveSearchOrFilter) {
                            // Search or filters narrowed the list to nothing:
                            // this is not an empty instance, so offer a reset
                            // instead of the "create your first link" card.
                            Text(strings["short_urls.noResultsTitle"], style = MaterialTheme.typography.titleMedium)
                            Text(
                                strings["short_urls.noResultsDescription"],
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            SecondaryActionButton(onClick = {
                                viewModel.search("")
                                viewModel.filterDomain(null)
                                viewModel.filterTags(emptyList())
                            }) { Text(strings["short_urls.reset"]) }
                        } else {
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
        }

        items(state.items, key = { it.shortCode + (it.domain ?: "") }) { item ->
            if (displaySettings.layout == ShortUrlLayout.LIST) {
                ShortUrlListItem(item, onClick = { onOpenDetail(item) }, onCopyShortUrl = onCopyShortUrl)
            } else {
                ShortUrlCard(item, showPreview = displaySettings.previewsEnabled, onClick = { onOpenDetail(item) }, onCopyShortUrl = onCopyShortUrl)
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
            // Phase 5: the wizard shows the resolved default domain, e.g.
            // "Standard-Domain (s.maralex.xyz)", instead of the bare label.
            defaultDomain = state.availableDomains.firstOrNull { it.isDefault }?.domain,
            tags = state.availableTags,
            saving = state.saving,
            onDismiss = { showCreate = false },
            onSave = { viewModel.create(it); showCreate = false },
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

    if (showSortDialog) {
        LinkPilotAlertDialog(
            onDismissRequest = { showSortDialog = false },
            title = { Text(strings["short_urls.sort"]) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ShortUrlSort.entries.forEach { sort ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = state.sortOrder == sort,
                                onClick = {
                                    viewModel.setSortOrder(sort)
                                    showSortDialog = false
                                },
                            )
                            Text(sortLabel(sort, strings))
                        }
                    }
                    SecondaryActionButton(modifier = Modifier.fillMaxWidth(), onClick = { showSortDialog = false }) { Text(strings["common.cancel"]) }
                }
            },
            confirmButton = {},
            dismissButton = null,
        )
    }

    if (showFilterDialog) {
        LinkPilotAlertDialog(
            onDismissRequest = { showFilterDialog = false },
            title = { Text(strings["short_urls.filter"]) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings["short_urls.domainLabel"], style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = state.domain == null, onClick = { viewModel.filterDomain(null) })
                        Text(strings["short_urls.allDomains"])
                    }
                    state.availableDomains.forEach { shlinkDomain ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = state.domain == shlinkDomain.domain, onClick = { viewModel.filterDomain(shlinkDomain.domain) })
                            Text(
                                if (shlinkDomain.isDefault) "${shlinkDomain.domain} (${strings["short_urls.defaultDomain"]})"
                                else shlinkDomain.domain,
                            )
                        }
                    }
                    if (state.availableTags.isNotEmpty()) {
                        Text(strings["short_urls.filterTagsLabel"], style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        state.availableTags.forEach { tag ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = tag in state.tags,
                                    onCheckedChange = { checked ->
                                        viewModel.filterTags(if (checked) state.tags + tag else state.tags - tag)
                                    },
                                )
                                Text(tag)
                            }
                        }
                    }
                    SecondaryActionButton(modifier = Modifier.fillMaxWidth(), onClick = { showFilterDialog = false }) { Text(strings["common.cancel"]) }
                }
            },
            confirmButton = {},
            dismissButton = null,
        )
    }
}

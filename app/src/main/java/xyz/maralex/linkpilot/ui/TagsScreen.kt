package xyz.maralex.linkpilot.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun TagsScreen(viewModel: ShortUrlsViewModel, onSelectTag: (String) -> Unit) {
    val state by viewModel.state.collectAsState()
    var search by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { viewModel.loadMetadata() }
    val visibleTags = remember(state.availableTags, search) {
        state.availableTags.filter { it.contains(search, ignoreCase = true) }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 280.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Tags", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Organisiere deine Kurzlinks mit Tags und finde zusammengehörige Links schneller wieder.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Tags durchsuchen") },
                    singleLine = true,
                )
                Text(
                    "${visibleTags.size} Tags",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (state.error != null) {
                    Text("Tags konnten nicht geladen werden. Prüfe Verbindung und API-Berechtigungen.", color = MaterialTheme.colorScheme.error)
                }
            }
        }
        if (visibleTags.isEmpty() && !state.loading && state.error == null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (search.isBlank()) "Noch keine Tags vorhanden" else "Keine passenden Tags gefunden", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Erstelle einen Tag direkt beim Anlegen oder Bearbeiten einer Short URL. Shlink speichert Tags in Verbindung mit Kurzlinks.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        items(visibleTags, key = { it }) { tag ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onSelectTag(tag) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        Text(tag, style = MaterialTheme.typography.titleMedium)
                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.small) {
                            Text("TAG", Modifier.padding(horizontal = 9.dp, vertical = 5.dp), color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Zugehörige Short URLs anzeigen  →", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                "Tags werden beim Erstellen oder Bearbeiten einer Short URL angelegt. Unzugeordnete Tags können in Shlink nicht separat gespeichert werden.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

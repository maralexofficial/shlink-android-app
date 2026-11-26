package xyz.maralex.linkpilot.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Tags deiner Shlink-Instanz", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Tags helfen dir, Kurzlinks thematisch zu gruppieren. Wähle einen Tag, um die zugehörigen Short URLs zu sehen.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Tags suchen") },
            singleLine = true,
        )
        if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.error?.let {
            Text("Tags konnten nicht geladen werden. Prüfe Verbindung und API-Berechtigungen.", color = MaterialTheme.colorScheme.error)
        }
        if (visibleTags.isEmpty() && !state.loading && state.error == null) {
            TagsEmptyState(
                if (search.isBlank()) "Noch keine Tags vorhanden" else "Keine passenden Tags gefunden",
                "Neue Tags entstehen, wenn du beim Erstellen oder Bearbeiten einer Short URL einen Tag vergibst.",
            )
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(visibleTags, key = { it }) { tag ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onSelectTag(tag) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(tag, style = MaterialTheme.typography.titleMedium)
                            Text("Short URLs mit diesem Tag anzeigen", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("Anzeigen  →", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        Text(
            "Tags werden beim Erstellen oder Bearbeiten einer Short URL angelegt. Shlink unterstützt keine unabhängigen, unzugeordneten Tags.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TagsEmptyState(title: String, message: String) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

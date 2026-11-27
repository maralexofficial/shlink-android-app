package xyz.maralex.linkpilot.ui

import xyz.maralex.linkpilot.LocalLocaleStrings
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
import xyz.maralex.linkpilot.domain.shorturl.ShlinkDomain

@Composable
fun DomainsScreen(viewModel: ShortUrlsViewModel, onSelectDomain: (String) -> Unit) {
    val strings = LocalLocaleStrings.current
    val state by viewModel.state.collectAsState()
    var search by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { viewModel.loadMetadata() }
    val visibleDomains = remember(state.availableDomains, search) {
        state.availableDomains.filter { it.domain.contains(search, ignoreCase = true) }
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 300.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings["domains.title"], style = MaterialTheme.typography.headlineSmall)
                Text("Übersicht der Domains, die deiner Shlink-Instanz zur Verfügung stehen.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(value = search, onValueChange = { search = it }, modifier = Modifier.fillMaxWidth(), label = { Text(strings["domains.search"]) }, singleLine = true)
                Text("${visibleDomains.size} Domains", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (state.error != null) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(strings["domains.error"], style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                            Text(strings["domains.errorDescription"], color = MaterialTheme.colorScheme.onErrorContainer)
                            OutlinedButton(onClick = viewModel::loadMetadata) { Text(strings["domains.retry"]) }
                        }
                    }
                } else if (state.loading && state.availableDomains.isEmpty()) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(Modifier.fillMaxWidth().padding(18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                            Column { Text(strings["domains.loading"], style = MaterialTheme.typography.titleMedium); Text("Daten werden von Shlink abgerufen.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                    }
                }
            }
        }
        if (visibleDomains.isEmpty() && !state.loading && state.error == null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (search.isBlank()) "Noch keine Domains gefunden" else "Keine passenden Domains", style = MaterialTheme.typography.titleMedium)
                        Text("Domains werden auf dem Shlink-Server konfiguriert. Sobald sie dort verfügbar sind, erscheinen sie hier.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        items(visibleDomains, key = ShlinkDomain::domain) { domain ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text(domain.domain, style = MaterialTheme.typography.titleMedium)
                        if (domain.isDefault) Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.small) {
                            Text("STANDARD", Modifier.padding(horizontal = 9.dp, vertical = 5.dp), color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SecondaryActionButton(onClick = { onSelectDomain(domain.domain) }, modifier = Modifier.fillMaxWidth()) { Text("Kurzlinks dieser Domain anzeigen  →") }
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text("Domains werden serverseitig verwaltet. LinkPilot zeigt sie an und verwendet sie beim Erstellen von Short URLs.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
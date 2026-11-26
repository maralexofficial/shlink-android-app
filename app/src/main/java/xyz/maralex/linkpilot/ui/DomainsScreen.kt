package xyz.maralex.linkpilot.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import xyz.maralex.linkpilot.domain.shorturl.ShlinkDomain

@Composable
fun DomainsScreen(viewModel: ShortUrlsViewModel, onSelectDomain: (String) -> Unit) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(Unit) { viewModel.loadMetadata() }
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Domains deiner Shlink-Instanz", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Hier findest du alle Domains, die in dieser Instanz für Kurzlinks oder Weiterleitungen verwendet werden.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.error?.let {
            Text("Domains konnten nicht geladen werden. Prüfe Verbindung und API-Berechtigungen.", color = MaterialTheme.colorScheme.error)
        }
        if (state.availableDomains.isEmpty() && !state.loading && state.error == null) {
            DomainEmptyState("Noch keine Domains gefunden", "Domains erscheinen hier, sobald sie in Shlink für Kurzlinks oder Weiterleitungen verwendet bzw. konfiguriert wurden.")
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.availableDomains, key = ShlinkDomain::domain) { domain ->
                DomainCard(domain, onClick = { onSelectDomain(domain.domain) })
            }
        }
        Text(
            "Hinweis: Domains werden auf dem Shlink-Server konfiguriert. Die REST-API stellt sie in der App zur Ansicht und Auswahl bereit.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DomainCard(domain: ShlinkDomain, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(domain.domain, style = MaterialTheme.typography.titleMedium)
                Text("Tippen, um Short URLs dieser Domain anzuzeigen", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (domain.isDefault) {
                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.small) {
                    Text("STANDARD", Modifier.padding(horizontal = 9.dp, vertical = 5.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun DomainEmptyState(title: String, message: String) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

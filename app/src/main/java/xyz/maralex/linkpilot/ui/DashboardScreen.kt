package xyz.maralex.linkpilot.ui

import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import xyz.maralex.linkpilot.LocalLocaleStrings
import xyz.maralex.linkpilot.domain.connection.ConnectionProfile

@Composable
internal fun DashboardScreen(
    profile: ConnectionProfile?,
    onNavigate: (AppDestination) -> Unit,
) {
    val strings = LocalLocaleStrings.current
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 280.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings["dashboard.title"], style = MaterialTheme.typography.headlineMedium)
                Text(strings["dashboard.intro"], color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (profile != null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(strings["dashboard.activeInstance"], style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(profile.name, style = MaterialTheme.typography.titleLarge)
                        Text(profile.serverUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item { DashboardAction(strings["navigation.shortUrls"], strings["dashboard.shortUrlsDescription"], "↗") { onNavigate(AppDestination.SHORT_URLS) } }
        item { DashboardAction(strings["navigation.domains"], strings["dashboard.domainsDescription"], "◎") { onNavigate(AppDestination.DOMAINS) } }
        item { DashboardAction(strings["navigation.tags"], strings["dashboard.tagsDescription"], "#") { onNavigate(AppDestination.TAGS) } }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Row(
                    Modifier.fillMaxWidth().padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(strings["dashboard.configure"], style = MaterialTheme.typography.titleMedium)
                        Text(strings["dashboard.configureDescription"], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    SecondaryActionButton(onClick = { onNavigate(AppDestination.INSTANCE_SETTINGS) }) { Text(strings["dashboard.open"]) }
                }
            }
        }
    }
}

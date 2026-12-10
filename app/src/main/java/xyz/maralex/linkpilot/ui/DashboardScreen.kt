package xyz.maralex.linkpilot.ui

import androidx.compose.foundation.clickable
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
import xyz.maralex.linkpilot.domain.shorturl.WeeklyTopLink

@Composable
internal fun DashboardScreen(
    profile: ConnectionProfile?,
    weeklyTopLinks: WeeklyTopLinksUiState = WeeklyTopLinksUiState(),
    onNavigate: (AppDestination) -> Unit,
    onOpenTopLink: (WeeklyTopLink) -> Unit = {},
    onRetryTopLinks: () -> Unit = {},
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
        // Weekly top links: most-visited short links of the last 7 days
        // (non-bot visits, counted from the server's global visits list).
        // Shown only with an active profile; a failed load shows its own
        // message and a retry button, never an empty list as data.
        if (profile != null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings["dashboard.topLinksTitle"], style = MaterialTheme.typography.titleMedium)
                        val topLinks = weeklyTopLinks.result
                        when {
                            weeklyTopLinks.failed -> {
                                Text(
                                    strings["dashboard.topLinksFailed"],
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                SecondaryActionButton(onClick = onRetryTopLinks) {
                                    Text(strings["dashboard.retry"])
                                }
                            }
                            topLinks == null -> {
                                Text(
                                    strings["dashboard.topLinksLoading"],
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            topLinks.links.isEmpty() -> {
                                Text(
                                    strings["dashboard.topLinksEmpty"],
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            else -> {
                                topLinks.links.forEachIndexed { index, link ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clickable { onOpenTopLink(link) },
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            "${index + 1}.",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                            Text(
                                                link.title ?: link.shortCode,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                link.shortUrl,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Text(
                                            strings["dashboard.topLinkVisits"].replace(
                                                "{count}",
                                                link.weeklyVisits.toString(),
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (topLinks.capped) {
                                    Text(
                                        strings["dashboard.topLinksCapped"].replace(
                                            "{count}",
                                            topLinks.visitsExamined.toString(),
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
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

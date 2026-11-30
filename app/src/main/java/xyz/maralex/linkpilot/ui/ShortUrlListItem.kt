package xyz.maralex.linkpilot.ui
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import xyz.maralex.linkpilot.LocalLocaleStrings
import xyz.maralex.linkpilot.domain.shorturl.ShortUrl

@Composable
internal fun ShortUrlListItem(item: ShortUrl, onClick: () -> Unit) {
    val strings = LocalLocaleStrings.current
    LinkPilotCard(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        contentPadding = 16.dp,
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Text(item.title ?: item.shortCode, style = MaterialTheme.typography.titleMedium)
        Text(item.shortUrl, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        Text(item.longUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(strings["short_urls.visits"].replace("{count}", item.totalVisits.toString()), style = MaterialTheme.typography.labelMedium)
            TextButton(onClick = onClick) { Text(strings["short_urls.showDetails"]) }
        }
    }
}

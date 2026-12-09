package xyz.maralex.linkpilot.ui
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import xyz.maralex.linkpilot.LocalLocaleStrings
import xyz.maralex.linkpilot.domain.shorturl.ShortUrl

@Composable
internal fun ShortUrlCard(
    item: ShortUrl,
    showPreview: Boolean,
    onClick: () -> Unit,
    // Copies the short URL; the parent owns the clipboard write plus feedback
    // (see the ShortUrlsScreen wiring snippet in phase3/NOTES.md). Defaults to
    // no-op so existing call sites keep compiling unchanged.
    onCopyShortUrl: (String) -> Unit = {},
) {
    val strings = LocalLocaleStrings.current
    LinkPilotCard(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        contentPadding = 18.dp,
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(item.title ?: item.shortCode, style = MaterialTheme.typography.titleLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            item.shortUrl,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        CopyIconButton(
                            onClick = { onCopyShortUrl(item.shortUrl) },
                            contentDescription = strings["common.copy"],
                        )
                    }
                }
                if (showPreview) UrlPreview(item.longUrl)
            }
            Text(item.longUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(strings["short_urls.visits"].replace("{count}", item.totalVisits.toString()), style = MaterialTheme.typography.labelMedium)
                SecondaryActionButton(onClick = onClick) { Text(strings["short_urls.showDetails"]) }
            }
            if (item.tags.isNotEmpty()) {
                Text(item.tags.joinToString("  ·  "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

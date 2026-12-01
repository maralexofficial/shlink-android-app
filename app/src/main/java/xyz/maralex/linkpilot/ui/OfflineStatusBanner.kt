package xyz.maralex.linkpilot.ui

import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import xyz.maralex.linkpilot.LocalLocaleStrings

@Composable
internal fun OfflineStatusBanner(onRetry: () -> Unit) {
    val strings = LocalLocaleStrings.current
    Surface(color = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(strings["common.offline"], style = MaterialTheme.typography.titleSmall)
                Text(strings["common.offlineDescription"], style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = onRetry) { Text(strings["common.retry"]) }
        }
    }
}

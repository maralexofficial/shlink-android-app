package xyz.maralex.linkpilot.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import xyz.maralex.linkpilot.LocalLocaleStrings
import xyz.maralex.linkpilot.domain.connection.ConnectionProfile

@Composable
internal fun InstanceSettingsScreen(profile: ConnectionProfile?, onManageInstances: () -> Unit) {
    val strings = LocalLocaleStrings.current
    Column(
        Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(strings["instances.connectionDetails"], color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (profile != null) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings["instances.activeProfile"], style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(profile.name, style = MaterialTheme.typography.titleLarge)
                    Text(profile.serverUrl, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(strings["instances.apiAccess"], style = MaterialTheme.typography.titleSmall)
                    Text(strings["instances.apiKeyHint"], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        OutlinedButton(onClick = onManageInstances) { Text(strings["instances.manageProfiles"]) }
    }
}

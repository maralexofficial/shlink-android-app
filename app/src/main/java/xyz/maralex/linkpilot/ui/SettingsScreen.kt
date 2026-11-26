package xyz.maralex.linkpilot.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text("Einstellungen", style = MaterialTheme.typography.headlineLarge)
        Text(
            "App-weite Einstellungen gelten unabhängig von der ausgewählten Shlink-Instanz.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Erscheinungsbild", style = MaterialTheme.typography.titleMedium)
                Text(
                    "LinkPilot verwendet aktuell die Darstellung und das Farbschema deiner Systemeinstellung.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Über LinkPilot", style = MaterialTheme.typography.titleMedium)
                Text("Version 0.1.0", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

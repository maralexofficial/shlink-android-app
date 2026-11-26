package xyz.maralex.linkpilot.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen() {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Text("Einstellungen", style = MaterialTheme.typography.headlineLarge)
        Text("App-weite Einstellungen gelten unabhängig von der ausgewählten Shlink-Instanz.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Erscheinungsbild", style = MaterialTheme.typography.titleMedium)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Dark Mode")
                    Text("Aktiv", color = MaterialTheme.colorScheme.primary)
                }
                Text("Die HEARO-inspirierte dunkle Farbpalette ist aktuell der verbindliche App-Modus. Light Mode folgt als eigener Umsetzungsschritt.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Über LinkPilot", style = MaterialTheme.typography.titleMedium)
                Text("Version 0.1.0", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

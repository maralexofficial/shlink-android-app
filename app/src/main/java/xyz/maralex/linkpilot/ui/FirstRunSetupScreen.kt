package xyz.maralex.linkpilot.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import xyz.maralex.linkpilot.domain.connection.ConnectionTestResult

@Composable
fun FirstRunSetupScreen(viewModel: ConnectionProfilesViewModel, onComplete: () -> Unit) {
    val state by viewModel.state.collectAsState()
    var profileName by remember { mutableStateOf("") }
    var serverUrl by remember { mutableStateOf("https://") }
    var apiKey by remember { mutableStateOf("") }

    LaunchedEffect(state.saveCompleted) {
        if (state.saveCompleted) onComplete()
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Willkommen bei LinkPilot", style = MaterialTheme.typography.headlineLarge)
            Text(
                "Richte deine erste Shlink-Instanz ein. Danach kannst du weitere Instanzen jederzeit im Instanz-Manager hinzufügen.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("1. Instanz verbinden", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(profileName, { profileName = it }, Modifier.fillMaxWidth(), label = { Text("Profilname") }, singleLine = true, enabled = !state.saving)
                OutlinedTextField(serverUrl, { serverUrl = it }, Modifier.fillMaxWidth(), label = { Text("Shlink-Server-URL (HTTPS)") }, placeholder = { Text("https://shlink.example.com") }, singleLine = true, enabled = !state.saving)
                OutlinedTextField(apiKey, { apiKey = it }, Modifier.fillMaxWidth(), label = { Text("API-Key") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, enabled = !state.saving)
                if (state.error) StatusBanner("Profil konnte nicht gespeichert werden. Bitte Eingaben prüfen.", success = false)
                state.draftTestResult?.let { result ->
                    StatusBanner(connectionResultText(result), success = result == ConnectionTestResult.Connected)
                }
                Button(
                    onClick = { viewModel.saveProfile(profileName, serverUrl, apiKey) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.saving && profileName.isNotBlank() && serverUrl.startsWith("https://", true) && apiKey.isNotBlank(),
                ) {
                    if (state.saving) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text("Verbindung prüfen & speichern")
                }
            }
        }
        Text(
            "Der API-Key wird erst nach erfolgreicher Verbindungsprüfung lokal geschützt gespeichert.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

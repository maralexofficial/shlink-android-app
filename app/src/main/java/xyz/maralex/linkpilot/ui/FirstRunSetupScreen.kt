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
    var setupSubmitted by remember { mutableStateOf(false) }
    var testStarted by remember { mutableStateOf(false) }
    LaunchedEffect(setupSubmitted, state.activeProfileId, state.profiles) {
        val id = state.activeProfileId
        if (setupSubmitted && !testStarted && id != null && state.profiles.any { it.id == id }) {
            testStarted = true
            viewModel.testProfile(id)
        }
    }
    LaunchedEffect(state.error, state.saving, state.profiles) {
        if (state.error && !state.saving && state.profiles.isEmpty()) {
            setupSubmitted = false
            testStarted = false
        }
    }
    val activeProfileId = state.activeProfileId
    val testResult = activeProfileId?.let(state.testResults::get)
    LaunchedEffect(testResult) {
        if (testResult == ConnectionTestResult.Connected) onComplete()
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
                OutlinedTextField(profileName, { profileName = it }, Modifier.fillMaxWidth(), label = { Text("Profilname") }, singleLine = true, enabled = !state.saving && !setupSubmitted)
                OutlinedTextField(serverUrl, { serverUrl = it }, Modifier.fillMaxWidth(), label = { Text("Shlink-Server-URL (HTTPS)") }, placeholder = { Text("https://shlink.example.com") }, singleLine = true, enabled = !state.saving && !setupSubmitted)
                OutlinedTextField(apiKey, { apiKey = it }, Modifier.fillMaxWidth(), label = { Text("API-Key") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, enabled = !state.saving && !setupSubmitted)
                if (state.error) Text("Das Profil konnte nicht gespeichert werden. Prüfe Server-Adresse und Eingaben.", color = MaterialTheme.colorScheme.error)
                if (setupSubmitted && state.testingProfileId != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                        Text("Verbindung und API-Key werden geprüft …")
                    }
                }
                if (testResult != null && testResult != ConnectionTestResult.Connected) {
                    Text("Die Verbindung konnte nicht bestätigt werden. Du kannst die Angaben prüfen oder später fortfahren.", color = MaterialTheme.colorScheme.error)
                }
                Button(
                    onClick = { setupSubmitted = true; viewModel.saveProfile(profileName, serverUrl, apiKey) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.saving && !setupSubmitted && profileName.isNotBlank() && serverUrl.startsWith("https://", true) && apiKey.isNotBlank(),
                ) {
                    if (state.saving) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text("Instanz speichern und verbinden")
                }
                if (testResult != null && testResult != ConnectionTestResult.Connected) {
                    OutlinedButton(onClick = { activeProfileId?.let(viewModel::testProfile) }, modifier = Modifier.fillMaxWidth(), enabled = state.testingProfileId == null) {
                        Text("Erneut testen")
                    }
                    TextButton(onClick = onComplete, modifier = Modifier.fillMaxWidth()) {
                        Text("Trotzdem fortfahren")
                    }
                }
            }
        }
        Text(
            "Dein API-Key wird lokal geschützt auf diesem Gerät gespeichert und direkt an deine Shlink-Instanz gesendet.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
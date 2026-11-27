package xyz.maralex.linkpilot.ui

import xyz.maralex.linkpilot.LocalLocaleStrings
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
    val strings = LocalLocaleStrings.current
    val state by viewModel.state.collectAsState()
    var profileName by remember { mutableStateOf("") }
    var serverUrl by remember { mutableStateOf("https://") }
    var apiKey by remember { mutableStateOf("") }
    LaunchedEffect(state.saveCompleted) { if (state.saveCompleted) onComplete() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(strings["first_run.title"], style = MaterialTheme.typography.headlineLarge)
            Text(strings["first_run.intro"], color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(strings["first_run.step"], style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(profileName, { profileName = it }, Modifier.fillMaxWidth(), label = { Text(strings["first_run.profileName"]) }, singleLine = true, enabled = !state.saving)
                OutlinedTextField(serverUrl, { serverUrl = it }, Modifier.fillMaxWidth(), label = { Text(strings["first_run.serverUrl"]) }, placeholder = { Text("https://shlink.example.com") }, singleLine = true, enabled = !state.saving)
                OutlinedTextField(apiKey, { apiKey = it }, Modifier.fillMaxWidth(), label = { Text(strings["first_run.apiKey"]) }, visualTransformation = PasswordVisualTransformation(), singleLine = true, enabled = !state.saving)
                if (state.error) StatusBanner(strings["first_run.error"], success = false)
                state.draftTestResult?.let { StatusBanner(connectionResultText(it), success = it == ConnectionTestResult.Connected) }
                Button(onClick = { viewModel.saveProfile(profileName, serverUrl, apiKey) }, modifier = Modifier.fillMaxWidth(), enabled = !state.saving && profileName.isNotBlank() && serverUrl.startsWith("https://", true) && apiKey.isNotBlank()) {
                    if (state.saving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text(strings["first_run.save"])
                }
            }
        }
        Text(strings["first_run.apiHint"], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

package xyz.maralex.linkpilot.ui

import xyz.maralex.linkpilot.LocalLocaleStrings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import xyz.maralex.linkpilot.domain.connection.ConnectionTestResult
import xyz.maralex.linkpilot.domain.connection.ConnectionProfileValidator

@Composable
fun FirstRunSetupScreen(viewModel: ConnectionProfilesViewModel, onComplete: () -> Unit) {
    val strings = LocalLocaleStrings.current
    val state by viewModel.state.collectAsState()
    var profileName by remember { mutableStateOf("") }
    var serverUrl by remember { mutableStateOf("https://") }
    val apiKeyState = remember { SensitiveTextState() }
    val apiKey = apiKeyState.value

    LaunchedEffect(state.saveCompleted) {
        if (state.saveCompleted) {
            apiKeyState.clear()
            onComplete()
        }
    }
    DisposableEffect(Unit) {
        onDispose { apiKeyState.clear() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = MaterialTheme.shapes.small,
            ) {
                Text(
                    strings["first_run.stepTitle"],
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            Text(
                strings["first_run.title"],
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                strings["first_run.intro"],
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge,
            )
        }

        LinkPilotCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = 20.dp,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(strings["first_run.connectionHeading"], style = MaterialTheme.typography.titleLarge)
                Text(
                    strings["first_run.connectionDescription"],
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            OutlinedTextField(
                value = profileName,
                onValueChange = { profileName = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(strings["first_run.profileName"]) },
                singleLine = true,
                enabled = !state.saving,
                shape = MaterialTheme.shapes.medium,
            )
            OutlinedTextField(
                value = serverUrl,
                onValueChange = { serverUrl = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(strings["first_run.serverUrl"]) },
                placeholder = { Text("https://shlink.example.com") },
                supportingText = {
                    Text(
                        if (serverUrl.trim().length > "https://".length && !ConnectionProfileValidator.isValidServerUrl(serverUrl))
                            strings["first_run.serverDomainError"]
                        else strings["first_run.serverDescription"],
                    )
                },
                isError = serverUrl.trim().length > "https://".length && !ConnectionProfileValidator.isValidServerUrl(serverUrl),
                singleLine = true,
                enabled = !state.saving,
                shape = MaterialTheme.shapes.medium,
            )
            OutlinedTextField(
                value = apiKey,
                onValueChange = apiKeyState::update,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(strings["first_run.apiKey"]) },
                supportingText = { Text(strings["first_run.apiKeyDescription"]) },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                enabled = !state.saving,
                shape = MaterialTheme.shapes.medium,
            )

            if (state.error) {
                StatusBanner(strings["first_run.error"], success = false)
            }
            state.draftTestResult?.let {
                StatusBanner(
                    connectionResultText(it),
                    success = it == ConnectionTestResult.Connected,
                )
            }

            Button(
                onClick = { viewModel.saveProfile(profileName, serverUrl, apiKey) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                enabled = !state.saving &&
                    profileName.isNotBlank() &&
                    ConnectionProfileValidator.isValidServerUrl(serverUrl) &&
                    apiKey.isNotBlank(),
            ) {
                if (state.saving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Text(strings["first_run.save"])
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            shape = MaterialTheme.shapes.medium,
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Text("🔒", style = MaterialTheme.typography.titleLarge)
                Text(
                    strings["first_run.privacyNote"],
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

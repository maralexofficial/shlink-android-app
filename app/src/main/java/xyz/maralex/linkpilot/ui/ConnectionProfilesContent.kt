package xyz.maralex.linkpilot.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import xyz.maralex.linkpilot.R
import xyz.maralex.linkpilot.domain.connection.ConnectionProfile
import xyz.maralex.linkpilot.domain.connection.ConnectionTestResult

@Composable
private fun ConnectionProfilesContent(viewModel: ConnectionProfilesViewModel) {
    val state by viewModel.state.collectAsState()
    var name by remember { mutableStateOf("") }
    var serverUrl by remember { mutableStateOf("") }
    var apiKey by remember { mutableStateOf("") }
    var profilePendingDelete by remember { mutableStateOf<ConnectionProfile?>(null) }

    LaunchedEffect(state.editingProfileId, state.profiles) {
        val profile = state.profiles.firstOrNull { it.id == state.editingProfileId }
        if (profile != null) {
            name = profile.name
            serverUrl = profile.serverUrl
            apiKey = ""
        } else if (state.editingProfileId == null) {
            name = ""; serverUrl = ""; apiKey = ""
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.welcome_title), style = MaterialTheme.typography.headlineLarge)
                Text(stringResource(R.string.welcome_subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item { Text(stringResource(R.string.connections_section_title), style = MaterialTheme.typography.titleLarge) }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (state.editingProfileId == null) stringResource(R.string.save_profile) else stringResource(R.string.update_profile))
                    OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.profile_name_label)) }, singleLine = true)
                    OutlinedTextField(serverUrl, { serverUrl = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.server_url_label)) }, singleLine = true)
                    OutlinedTextField(
                        apiKey, { apiKey = it }, Modifier.fillMaxWidth(),
                        label = { Text(if (state.editingProfileId == null) stringResource(R.string.api_key_label) else stringResource(R.string.api_key_optional_label)) },
                        visualTransformation = PasswordVisualTransformation(), singleLine = true,
                    )
                    if (state.error) Text(stringResource(R.string.profile_save_error), color = MaterialTheme.colorScheme.error)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.saveProfile(name, serverUrl, apiKey); apiKey = "" },
                            enabled = !state.saving && name.isNotBlank() && serverUrl.isNotBlank() && (state.editingProfileId != null || apiKey.isNotBlank()),
                        ) { Text(if (state.editingProfileId == null) stringResource(R.string.save_profile) else stringResource(R.string.update_profile)) }
                        if (state.editingProfileId != null) TextButton(onClick = viewModel::cancelEdit) { Text(stringResource(R.string.cancel_edit)) }
                    }
                }
            }
        }
        if (state.profiles.isEmpty() && !state.isLoading) {
            item {
                Text(stringResource(R.string.connections_empty_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.connections_empty_body), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (state.profiles.isNotEmpty()) {
            item { Text(stringResource(R.string.profiles_title), style = MaterialTheme.typography.titleLarge) }
            items(state.profiles, key = ConnectionProfile::id) { profile ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(profile.name, style = MaterialTheme.typography.titleMedium)
                            if (profile.id == state.activeProfileId) Text(stringResource(R.string.active_profile), color = MaterialTheme.colorScheme.primary)
                        }
                        Text(profile.serverUrl, style = MaterialTheme.typography.bodySmall)
                        state.testResults[profile.id]?.let { Text(connectionResultText(it)) }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (profile.id != state.activeProfileId) TextButton(onClick = { viewModel.setActive(profile.id) }) { Text(stringResource(R.string.set_active_profile)) }
                            TextButton(onClick = { viewModel.testProfile(profile.id) }, enabled = state.testingProfileId != profile.id) {
                                Text(if (state.testingProfileId == profile.id) stringResource(R.string.connection_testing) else stringResource(R.string.test_connection))
                            }
                            TextButton(onClick = { viewModel.editProfile(profile) }) { Text(stringResource(R.string.edit_profile)) }
                            TextButton(onClick = { profilePendingDelete = profile }) { Text(stringResource(R.string.delete_profile)) }
                        }
                    }
                }
            }
        }
    }
    profilePendingDelete?.let { profile ->
        AlertDialog(
            onDismissRequest = { profilePendingDelete = null },
            title = { Text(stringResource(R.string.delete_profile)) },
            text = { Text(stringResource(R.string.confirm_delete_profile, profile.name)) },
            confirmButton = { TextButton(onClick = { viewModel.deleteProfile(profile.id); profilePendingDelete = null }) { Text(stringResource(R.string.delete_profile)) } },
            dismissButton = { TextButton(onClick = { profilePendingDelete = null }) { Text(stringResource(R.string.cancel_edit)) } },
        )
    }
}

@Composable
private fun connectionResultText(result: ConnectionTestResult): String = when (result) {
    ConnectionTestResult.Connected -> stringResource(R.string.connection_connected)
    ConnectionTestResult.Unauthorized -> stringResource(R.string.connection_unauthorized)
    ConnectionTestResult.CredentialUnavailable -> stringResource(R.string.connection_credential_unavailable)
    ConnectionTestResult.Forbidden -> stringResource(R.string.connection_forbidden)
    ConnectionTestResult.Unreachable -> stringResource(R.string.connection_unreachable)
    ConnectionTestResult.NetworkError -> stringResource(R.string.connection_network_error)
    ConnectionTestResult.DnsError -> stringResource(R.string.connection_dns_error)
    ConnectionTestResult.TlsError -> stringResource(R.string.connection_tls_error)
    ConnectionTestResult.Timeout -> stringResource(R.string.connection_timeout)
    is ConnectionTestResult.ApiError -> stringResource(R.string.connection_api_error, result.status)
}

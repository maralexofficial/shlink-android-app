package xyz.maralex.linkpilot.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import xyz.maralex.linkpilot.R
import xyz.maralex.linkpilot.domain.connection.ConnectionProfile
import xyz.maralex.linkpilot.domain.connection.ConnectionTestResult

@Composable
fun LinkPilotApp(viewModel: ConnectionProfilesViewModel) {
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
            name = ""
            serverUrl = ""
            apiKey = ""
        }
    }

    Scaffold { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.welcome_title), style = MaterialTheme.typography.headlineLarge)
                    Text(
                        stringResource(R.string.welcome_subtitle),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item {
                Text(stringResource(R.string.connections_section_title), style = MaterialTheme.typography.titleLarge)
            }
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            if (state.editingProfileId == null) stringResource(R.string.save_profile)
                            else stringResource(R.string.update_profile),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.profile_name_label)) },
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = serverUrl,
                            onValueChange = { serverUrl = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.server_url_label)) },
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = apiKey,
                            onValueChange = { apiKey = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = {
                                Text(
                                    if (state.editingProfileId == null) stringResource(R.string.api_key_label)
                                    else stringResource(R.string.api_key_optional_label),
                                )
                            },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                        )
                        if (state.error) {
                            Text(stringResource(R.string.profile_save_error), color = MaterialTheme.colorScheme.error)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    viewModel.saveProfile(name, serverUrl, apiKey)
                                    apiKey = ""
                                },
                                enabled = !state.saving && name.isNotBlank() && serverUrl.isNotBlank() &&
                                    (state.editingProfileId != null || apiKey.isNotBlank()),
                            ) {
                                Text(
                                    if (state.editingProfileId == null) stringResource(R.string.save_profile)
                                    else stringResource(R.string.update_profile),
                                )
                            }
                            if (state.editingProfileId != null) {
                                TextButton(onClick = viewModel::cancelEdit) {
                                    Text(stringResource(R.string.cancel_edit))
                                }
                            }
                        }
                    }
                }
            }
            if (state.profiles.isEmpty() && !state.isLoading) {
                item {
                    Text(stringResource(R.string.connections_empty_title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.connections_empty_body),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (state.profiles.isNotEmpty()) {
                item {
                    Text(stringResource(R.string.profiles_title), style = MaterialTheme.typography.titleLarge)
                }
                items(state.profiles, key = ConnectionProfile::id) { profile ->
                    ConnectionProfileCard(
                        profile = profile,
                        active = profile.id == state.activeProfileId,
                        testing = state.testingProfileId == profile.id,
                        result = state.testResults[profile.id],
                        onActivate = { viewModel.setActive(profile.id) },
                        onEdit = { viewModel.editProfile(profile) },
                        onDelete = { profilePendingDelete = profile },
                        onTest = { viewModel.testProfile(profile.id) },
                    )
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }

    profilePendingDelete?.let { profile ->
        AlertDialog(
            onDismissRequest = { profilePendingDelete = null },
            title = { Text(stringResource(R.string.delete_profile)) },
            text = { Text(stringResource(R.string.confirm_delete_profile, profile.name)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteProfile(profile.id)
                    profilePendingDelete = null
                }) { Text(stringResource(R.string.delete_profile)) }
            },
            dismissButton = {
                TextButton(onClick = { profilePendingDelete = null }) {
                    Text(stringResource(R.string.cancel_edit))
                }
            },
        )
    }
}

@Composable
private fun ConnectionProfileCard(
    profile: ConnectionProfile,
    active: Boolean,
    testing: Boolean,
    result: ConnectionTestResult?,
    onActivate: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTest: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(profile.name, style = MaterialTheme.typography.titleMedium)
                if (active) Text(stringResource(R.string.active_profile), color = MaterialTheme.colorScheme.primary)
            }
            Text(profile.serverUrl, style = MaterialTheme.typography.bodySmall)
            result?.let {
                Text(connectionResultText(it), style = MaterialTheme.typography.bodySmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!active) TextButton(onClick = onActivate) { Text(stringResource(R.string.set_active_profile)) }
                TextButton(onClick = onTest, enabled = !testing) {
                    Text(if (testing) stringResource(R.string.connection_testing) else stringResource(R.string.test_connection))
                }
                TextButton(onClick = onEdit) { Text(stringResource(R.string.edit_profile)) }
                TextButton(onClick = onDelete) { Text(stringResource(R.string.delete_profile)) }
            }
        }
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
